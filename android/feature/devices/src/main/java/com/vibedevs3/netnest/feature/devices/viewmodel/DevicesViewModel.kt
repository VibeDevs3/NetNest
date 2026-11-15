package com.vibedevs3.netnest.feature.devices.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vibedevs3.netnest.core.common.network.meansBoxOffline
import com.vibedevs3.netnest.core.common.time.NetNestTimeFormat
import com.vibedevs3.netnest.core.ui.avatar.KidAvatarHelper
import com.vibedevs3.netnest.core.ui.text.UiText
import com.vibedevs3.netnest.domain.auth.repository.AppSettingsRepository
import com.vibedevs3.netnest.domain.device.model.Device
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
                val isConfigured = !configuredUrl.isNullOrBlank()
                _uiState.update { current ->
                    current.copy(
                        isBoxConfigured = isConfigured,
                        isBoxConnected = isConfigured && current.isBoxConnected,
                        isBoxReachable = isConfigured && current.isBoxReachable,
                        isLoading = isConfigured && current.devices.isEmpty() || current.isLoading
                    )
                }

                if (isConfigured) {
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
                val clientDevices = domainDevices.filter { device ->
                    val cat = device.deviceCategory?.lowercase().orEmpty()
                    val name = device.name.lowercase()
                    cat !in setOf("router", "gateway", "access_point") &&
                        !name.contains("router") &&
                        !name.contains("gateway") &&
                        !name.contains("netnest") &&
                        !name.contains("linux appliance") &&
                        !device.networkIdentifier.startsWith("ip-") &&
                        name != "none"
                }
                val uiModels = clientDevices.map { device ->
                    val profile = profileMap[device.profileId]
                    device.toUiModel(
                        profileName = profile?.name,
                        profileAvatarRes = profile?.let {
                            KidAvatarHelper.getAvatarForProfile(it.id, it.description).drawableResId
                        }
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
        if (!_uiState.value.isBoxConfigured) return

        viewModelScope.launch {
            _uiState.update {
                if (isInitial && it.devices.isEmpty()) {
                    it.copy(isLoading = true, errorMessage = null)
                } else {
                    it.copy(isRefreshing = true, errorMessage = null)
                }
            }

            val syncResult = syncDevicesUseCase(forceDiscovery = true)
            val reachable = !syncResult.exceptionOrNull().meansBoxOffline()

            _uiState.update { current ->
                current.copy(
                    isLoading = false,
                    isRefreshing = false,
                    isBoxConnected = reachable,
                    isBoxReachable = reachable,
                    isDeviceListFresh = reachable,
                    // Discovery failed: presence can no longer be trusted, so
                    // never leave devices displayed as "connected now".
                    devices = if (reachable) {
                        current.devices
                    } else {
                        current.devices.map { it.copy(isOnline = false) }
                    },
                    errorMessage = if (!reachable) {
                        UiText.StringResource(R.string.devices_error_sync_failed)
                    } else null
                )
            }
        }
    }

    /**
     * Called when the screen returns to the foreground. Re-scans so the list
     * reflects devices that joined or left the network while the app was away.
     */
    fun onScreenResumed() {
        if (!_uiState.value.isBoxConfigured) return
        refreshDevices(isInitial = false)
    }

    fun onDismissError() {
        _uiState.update { it.copy(errorMessage = null) }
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

    fun onToggleProtection(device: DeviceUiModel, enabled: Boolean) {
        viewModelScope.launch {
            _uiState.update { current ->
                current.copy(
                    devices = current.devices.map {
                        if (it.id == device.id) it.copy(isProtected = enabled, isBlocked = !enabled) else it
                    }
                )
            }
            val result = updateDeviceUseCase(id = device.id, enabled = enabled)
            if (result.isFailure) {
                _uiState.update { current ->
                    current.copy(
                        devices = current.devices.map {
                            if (it.id == device.id) it.copy(isProtected = !enabled, isBlocked = enabled) else it
                        }
                    )
                }
                _events.send(DevicesEvent.ShowMessage(UiText.StringResource(R.string.devices_error_update_failed)))
            } else {
                val msgRes = if (enabled) R.string.devices_protection_enabled else R.string.devices_protection_disabled
                _events.send(DevicesEvent.ShowMessage(UiText.StringResource(msgRes, device.headline)))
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
        val targetProfileId = profileId ?: com.vibedevs3.netnest.domain.device.model.PROFILE_ID_NONE

        viewModelScope.launch {
            _uiState.update { it.copy(isAssigningProfile = true) }
            val result = updateDeviceUseCase(id = device.id, profileId = targetProfileId)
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

    private fun Device.toUiModel(
        profileName: String?,
        profileAvatarRes: Int? = null
    ): DeviceUiModel {
        val formattedTime = (presenceUpdatedAt ?: lastSeen)?.let {
            NetNestTimeFormat.formatIsoDateTime(it)
        } ?: if (updatedAt.isNotBlank()) NetNestTimeFormat.formatIsoDateTime(updatedAt)
        else null

        val formattedFirstSeen = if (createdAt.isNotBlank()) {
            NetNestTimeFormat.formatIsoDateTime(createdAt)
        } else null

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
            isOnline = isOnline,
            isProtected = enabled,
            isBlocked = !enabled,
            assignedProfileId = profileId,
            assignedProfileName = profileName,
            assignedProfileAvatarRes = profileAvatarRes,
            connectedTime = formattedTime,
            firstSeenTime = formattedFirstSeen,
            originalHostname = name
        )
    }
}
