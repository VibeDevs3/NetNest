package com.vibedevs3.netnest.feature.profiles

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vibedevs3.netnest.core.ui.text.UiText
import com.vibedevs3.netnest.domain.auth.repository.AppSettingsRepository
import com.vibedevs3.netnest.domain.device.model.Device
import com.vibedevs3.netnest.domain.device.usecase.ObserveDevicesUseCase
import com.vibedevs3.netnest.domain.profile.model.Profile
import com.vibedevs3.netnest.domain.profile.usecase.CreateProfileUseCase
import com.vibedevs3.netnest.domain.profile.usecase.DeleteProfileUseCase
import com.vibedevs3.netnest.domain.profile.usecase.ObserveProfilesUseCase
import com.vibedevs3.netnest.domain.profile.usecase.SyncProfilesUseCase
import com.vibedevs3.netnest.domain.profile.usecase.UpdateProfileUseCase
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
import com.vibedevs3.netnest.domain.policy.model.Policy
import com.vibedevs3.netnest.domain.policy.usecase.ObservePoliciesUseCase
import kotlin.math.abs

@HiltViewModel
class ProfilesViewModel @Inject constructor(
    private val observeProfilesUseCase: ObserveProfilesUseCase,
    private val syncProfilesUseCase: SyncProfilesUseCase,
    private val createProfileUseCase: CreateProfileUseCase,
    private val updateProfileUseCase: UpdateProfileUseCase,
    private val deleteProfileUseCase: DeleteProfileUseCase,
    private val observeDevicesUseCase: ObserveDevicesUseCase,
    private val observePoliciesUseCase: ObservePoliciesUseCase,
    private val appSettingsRepository: AppSettingsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfilesUiState())
    val uiState: StateFlow<ProfilesUiState> = _uiState.asStateFlow()

    private val _events = Channel<ProfilesEvent>(Channel.BUFFERED)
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
                    refreshProfiles(isInitial = true)
                }
            }
        }
    }

    private fun observePersistedData() {
        viewModelScope.launch {
            combine(
                observeProfilesUseCase(),
                observeDevicesUseCase(),
                observePoliciesUseCase()
            ) { profiles, devices, policies ->
                val policyMap = policies.associateBy { it.id }
                val uiModels = mapToUiModels(profiles, devices, policyMap)
                val policyOptions = policies.map { PolicyUiOption(it.id, it.name) }
                uiModels to policyOptions
            }.collect { (uiModels, policyOptions) ->
                _uiState.update { current ->
                    val updatedDetail = current.selectedProfileForDetail?.let { selected ->
                        uiModels.find { it.id == selected.id }
                    }
                    current.copy(
                        profiles = uiModels,
                        availablePolicies = policyOptions,
                        isLoading = false,
                        selectedProfileForDetail = updatedDetail
                    )
                }
            }
        }
    }

    fun refreshProfiles(isInitial: Boolean = false) {
        if (!_uiState.value.isBoxConnected) return

        viewModelScope.launch {
            _uiState.update {
                if (isInitial && it.profiles.isEmpty()) {
                    it.copy(isLoading = true, errorMessage = null)
                } else {
                    it.copy(isRefreshing = true, errorMessage = null)
                }
            }

            val syncResult = syncProfilesUseCase()
            _uiState.update {
                it.copy(
                    isLoading = false,
                    isRefreshing = false,
                    errorMessage = if (syncResult.isFailure && !isInitial) {
                        UiText.StringResource(R.string.profiles_error_sync_failed)
                    } else {
                        null
                    }
                )
            }
        }
    }

    fun onConnectBoxClicked() {
        viewModelScope.launch {
            _events.send(ProfilesEvent.NavigateToConnectBox)
        }
    }

    fun onShowCreateClicked() {
        _uiState.update {
            it.copy(
                showCreateDialog = true,
                createNameInput = "",
                createDescInput = "",
                createPolicyIdInput = it.availablePolicies.firstOrNull()?.id,
                isCreating = false
            )
        }
    }

    fun onCreateNameChanged(name: String) {
        _uiState.update { it.copy(createNameInput = name) }
    }

    fun onCreateDescChanged(desc: String) {
        _uiState.update { it.copy(createDescInput = desc) }
    }

    fun onCreatePolicySelected(policyId: Int?) {
        _uiState.update { it.copy(createPolicyIdInput = policyId) }
    }

    fun onDismissCreate() {
        _uiState.update {
            it.copy(
                showCreateDialog = false,
                createNameInput = "",
                createDescInput = "",
                createPolicyIdInput = null,
                isCreating = false
            )
        }
    }

    fun onConfirmCreate() {
        val name = _uiState.value.createNameInput.trim()
        if (name.isBlank()) return
        val desc = _uiState.value.createDescInput.trim().ifBlank { null }
        val policyId = _uiState.value.createPolicyIdInput

        viewModelScope.launch {
            _uiState.update { it.copy(isCreating = true) }
            val result = createProfileUseCase(name = name, description = desc, policyId = policyId)
            _uiState.update {
                it.copy(
                    isCreating = false,
                    showCreateDialog = false,
                    createNameInput = "",
                    createDescInput = "",
                    createPolicyIdInput = null
                )
            }
            if (result.isSuccess) {
                _events.send(ProfilesEvent.ShowMessage(UiText.StringResource(R.string.profiles_success_created)))
            } else {
                _events.send(ProfilesEvent.ShowMessage(UiText.StringResource(R.string.profiles_error_create_failed)))
            }
        }
    }

    fun onEditClicked(profile: ProfileUiModel) {
        _uiState.update {
            it.copy(
                selectedProfileForEdit = profile,
                editNameInput = profile.name,
                editDescInput = profile.description.orEmpty(),
                editPolicyIdInput = profile.policyId,
                isEditing = false
            )
        }
    }

    fun onEditNameChanged(name: String) {
        _uiState.update { it.copy(editNameInput = name) }
    }

    fun onEditDescChanged(desc: String) {
        _uiState.update { it.copy(editDescInput = desc) }
    }

    fun onEditPolicySelected(policyId: Int?) {
        _uiState.update { it.copy(editPolicyIdInput = policyId) }
    }

    fun onDismissEdit() {
        _uiState.update {
            it.copy(
                selectedProfileForEdit = null,
                editNameInput = "",
                editDescInput = "",
                editPolicyIdInput = null,
                isEditing = false
            )
        }
    }

    fun onConfirmEdit() {
        val profile = _uiState.value.selectedProfileForEdit ?: return
        val newName = _uiState.value.editNameInput.trim()
        if (newName.isBlank()) return
        val newDesc = _uiState.value.editDescInput.trim().ifBlank { null }
        val policyId = _uiState.value.editPolicyIdInput

        viewModelScope.launch {
            _uiState.update { it.copy(isEditing = true) }
            val result = updateProfileUseCase(id = profile.id, name = newName, description = newDesc, policyId = policyId)
            _uiState.update {
                it.copy(
                    isEditing = false,
                    selectedProfileForEdit = null,
                    editNameInput = "",
                    editDescInput = "",
                    editPolicyIdInput = null
                )
            }
            if (result.isSuccess) {
                _events.send(ProfilesEvent.ShowMessage(UiText.StringResource(R.string.profiles_success_updated)))
            } else {
                _events.send(ProfilesEvent.ShowMessage(UiText.StringResource(R.string.profiles_error_update_failed)))
            }
        }
    }

    fun onToggleProtection(profile: ProfileUiModel, isProtected: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(updatingProfileId = profile.id) }
            val result = updateProfileUseCase(id = profile.id, enabled = isProtected)
            _uiState.update { it.copy(updatingProfileId = null) }
            if (result.isFailure) {
                _events.send(ProfilesEvent.ShowMessage(UiText.StringResource(R.string.profiles_error_update_failed)))
            }
        }
    }

    fun onDeleteClicked(profile: ProfileUiModel) {
        _uiState.update {
            it.copy(
                selectedProfileForDelete = profile,
                isDeleting = false
            )
        }
    }

    fun onDismissDelete() {
        _uiState.update {
            it.copy(
                selectedProfileForDelete = null,
                isDeleting = false
            )
        }
    }

    fun onConfirmDelete() {
        val profile = _uiState.value.selectedProfileForDelete ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(isDeleting = true) }
            val result = deleteProfileUseCase(id = profile.id)
            _uiState.update {
                it.copy(
                    isDeleting = false,
                    selectedProfileForDelete = null
                )
            }
            if (result.isSuccess) {
                _events.send(ProfilesEvent.ShowMessage(UiText.StringResource(R.string.profiles_success_deleted)))
            } else {
                _events.send(ProfilesEvent.ShowMessage(UiText.StringResource(R.string.profiles_error_delete_failed)))
            }
        }
    }

    fun onProfileClicked(profile: ProfileUiModel) {
        _uiState.update { it.copy(selectedProfileForDetail = profile) }
    }

    fun onDismissDetail() {
        _uiState.update { it.copy(selectedProfileForDetail = null) }
    }

    private fun mapToUiModels(
        profiles: List<Profile>,
        devices: List<Device>,
        policyMap: Map<Int, Policy>
    ): List<ProfileUiModel> {
        val devicesCountByProfile = devices.groupBy { it.profileId }
        return profiles.map { profile ->
            val assignedDevices = devicesCountByProfile[profile.id] ?: emptyList()
            val deviceCount = assignedDevices.size
            val deviceNames = assignedDevices.map { it.name.ifBlank { it.networkIdentifier } }
            val initial = profile.name.trim().take(1).uppercase().ifBlank { "?" }
            val colorIndex = abs(profile.id) % 4
            val policyName = profile.policyId?.let { policyMap[it]?.name }
            ProfileUiModel(
                id = profile.id,
                name = profile.name.ifBlank { "Child Profile" },
                description = profile.description,
                isProtected = profile.enabled,
                policyId = profile.policyId,
                policyName = policyName,
                linkedDeviceCount = deviceCount,
                linkedDeviceNames = deviceNames,
                avatarInitial = initial,
                avatarColorIndex = colorIndex
            )
        }
    }
}
