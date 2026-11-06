package com.vibedevs3.netnest.feature.devices.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vibedevs3.netnest.core.ui.text.UiText
import com.vibedevs3.netnest.domain.auth.repository.AppSettingsRepository
import com.vibedevs3.netnest.domain.device.model.Device
import com.vibedevs3.netnest.domain.device.usecase.DeleteDeviceUseCase
import com.vibedevs3.netnest.domain.device.usecase.ObserveDevicesUseCase
import com.vibedevs3.netnest.domain.device.usecase.SyncDevicesUseCase
import com.vibedevs3.netnest.domain.device.usecase.UpdateDeviceUseCase
import com.vibedevs3.netnest.domain.profile.usecase.ObserveProfilesUseCase
import com.vibedevs3.netnest.feature.devices.R
import com.vibedevs3.netnest.feature.devices.model.DeviceUiModel
import com.vibedevs3.netnest.feature.devices.model.DevicesEvent
import com.vibedevs3.netnest.feature.devices.model.DevicesUiState
import com.vibedevs3.netnest.feature.devices.model.ProfileOptionUiModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.collections.get

@HiltViewModel
class DevicesViewModel @Inject constructor(
    private val observeDevicesUseCase: ObserveDevicesUseCase,
    private val observeProfilesUseCase: ObserveProfilesUseCase,
    private val syncDevicesUseCase: SyncDevicesUseCase,
    private val updateDeviceUseCase: UpdateDeviceUseCase,
    private val deleteDeviceUseCase: DeleteDeviceUseCase,
    private val appSettingsRepository: AppSettingsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DevicesUiState())
    val uiState: StateFlow<DevicesUiState> = _uiState.asStateFlow()

    private val _events = Channel<DevicesEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        observeBoxConnection()
        observePersistedData()
    }

    private fun observeBoxConnection() {
        viewModelScope.launch {
            appSettingsRepository.boxBaseUrl.collect { result ->
                val configuredUrl = result.getOrNull()
                val isConnected = !configuredUrl.isNullOrBlank()
                _uiState.update { it.copy(isBoxConnected = isConnected) }

                if (isConnected) {
                    refreshDevices(isInitial = true)
                }
            }
        }
    }

    private fun observePersistedData() {
        viewModelScope.launch {
            combine(
                observeDevicesUseCase(),
                observeProfilesUseCase()
            ) { domainDevices, domainProfiles ->
                val profileMap = domainProfiles.associateBy { it.id }
                val profileOptions = domainProfiles.map {
                    ProfileOptionUiModel(id = it.id, name = it.name, description = it.description)
                }
                val uiModels = domainDevices.map { device ->
                    device.toUiModel(
                        profileName = profileMap[device.profileId]?.name
                    )
                }
                Pair(uiModels, profileOptions)
            }.collect { (devices, profiles) ->
                _uiState.update { current ->
                    val updatedDetail = current.selectedDeviceForDetail?.let { selected ->
                        devices.find { it.id == selected.id }
                    }
                    current.copy(
                        devices = devices,
                        profiles = profiles,
                        selectedDeviceForDetail = updatedDetail,
                        isLoading = false
                    )
                }
            }
        }
    }

    fun onConnectBoxClicked() {
        viewModelScope.launch {
            _events.send(DevicesEvent.NavigateToConnectBox)
        }
    }

    fun onDeviceClicked(device: DeviceUiModel) {
        _uiState.update { it.copy(selectedDeviceForDetail = device) }
    }

    fun onDismissDetail() {
        _uiState.update { it.copy(selectedDeviceForDetail = null) }
    }

    fun refreshDevices(isInitial: Boolean = false) {
        if (!_uiState.value.isBoxConnected) return

        viewModelScope.launch {
            _uiState.update {
                if (isInitial && it.devices.isEmpty()) {
                    it.copy(isLoading = true, errorMessage = null)
                } else {
                    it.copy(isRefreshing = true, errorMessage = null)
                }
            }

            val syncResult = syncDevicesUseCase(forceDiscovery = true)

            _uiState.update {
                it.copy(
                    isLoading = false,
                    isRefreshing = false,
                    errorMessage = if (syncResult.isFailure) {
                        UiText.StringResource(R.string.devices_error_sync_failed)
                    } else null
                )
            }
        }
    }

    fun onRenameClicked(device: DeviceUiModel) {
        _uiState.update {
            it.copy(
                selectedDeviceForRename = device,
                renameInput = device.customName ?: device.model ?: device.name
            )
        }
    }

    fun onRenameInputChanged(input: String) {
        _uiState.update { it.copy(renameInput = input) }
    }

    fun onDismissRename() {
        _uiState.update {
            it.copy(
                selectedDeviceForRename = null,
                renameInput = "",
                isRenaming = false
            )
        }
    }

    fun onConfirmRename() {
        val device = _uiState.value.selectedDeviceForRename ?: return
        val newName = _uiState.value.renameInput.trim()
        if (newName.isBlank()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isRenaming = true) }
            val result = updateDeviceUseCase(
                id = device.id,
                name = newName,
                customName = newName
            )
            _uiState.update {
                it.copy(
                    isRenaming = false,
                    selectedDeviceForRename = null,
                    renameInput = ""
                )
            }
            if (result.isSuccess) {
                _events.send(DevicesEvent.ShowMessage(UiText.StringResource(R.string.devices_success_renamed)))
            } else {
                _events.send(DevicesEvent.ShowMessage(UiText.StringResource(R.string.devices_error_update_failed)))
            }
        }
    }

    fun onAssignProfileClicked(device: DeviceUiModel) {
        _uiState.update { it.copy(selectedDeviceForProfileAssignment = device) }
    }

    fun onDismissAssignProfile() {
        _uiState.update {
            it.copy(
                selectedDeviceForProfileAssignment = null,
                isAssigningProfile = false
            )
        }
    }

    fun onConfirmAssignProfile(profileId: Int?) {
        val device = _uiState.value.selectedDeviceForProfileAssignment ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(isAssigningProfile = true) }
            val result = updateDeviceUseCase(id = device.id, profileId = profileId)
            _uiState.update {
                it.copy(
                    isAssigningProfile = false,
                    selectedDeviceForProfileAssignment = null
                )
            }
            if (result.isSuccess) {
                _events.send(DevicesEvent.ShowMessage(UiText.StringResource(R.string.devices_success_profile_assigned)))
            } else {
                _events.send(DevicesEvent.ShowMessage(UiText.StringResource(R.string.devices_error_update_failed)))
            }
        }
    }

    fun onToggleProtection(device: DeviceUiModel, isProtected: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(updatingDeviceId = device.id) }
            val result = updateDeviceUseCase(id = device.id, enabled = isProtected)
            _uiState.update { it.copy(updatingDeviceId = null) }
            if (result.isFailure) {
                _events.send(DevicesEvent.ShowMessage(UiText.StringResource(R.string.devices_error_update_failed)))
            }
        }
    }

    fun onDeleteClicked(device: DeviceUiModel) {
        _uiState.update { it.copy(selectedDeviceForDelete = device) }
    }

    fun onDismissDelete() {
        _uiState.update {
            it.copy(
                selectedDeviceForDelete = null,
                isDeleting = false
            )
        }
    }

    fun onConfirmDelete() {
        val device = _uiState.value.selectedDeviceForDelete ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(isDeleting = true) }
            val result = deleteDeviceUseCase(id = device.id)
            _uiState.update {
                it.copy(
                    isDeleting = false,
                    selectedDeviceForDelete = null,
                    selectedDeviceForDetail = null
                )
            }
            if (result.isSuccess) {
                _events.send(DevicesEvent.ShowMessage(UiText.StringResource(R.string.devices_success_deleted)))
            } else {
                _events.send(DevicesEvent.ShowMessage(UiText.StringResource(R.string.devices_error_delete_failed)))
            }
        }
    }

    private fun Device.toUiModel(profileName: String?): DeviceUiModel {
        return DeviceUiModel(
            id = id,
            name = name,
            customName = customName,
            brand = brand,
            model = model,
            deviceCategory = deviceCategory,
            confidenceScore = confidenceScore,
            ipAddress = ipAddress,
            macAddress = networkIdentifier,
            isOnline = lastSeen != null,
            isProtected = enabled,
            isBlocked = !enabled,
            assignedProfileId = profileId,
            assignedProfileName = profileName
        )
    }
}