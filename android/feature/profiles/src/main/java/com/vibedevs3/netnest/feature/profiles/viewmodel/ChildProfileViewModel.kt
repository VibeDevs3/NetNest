package com.vibedevs3.netnest.feature.profiles.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vibedevs3.netnest.core.ui.avatar.KidAvatarHelper
import com.vibedevs3.netnest.feature.profiles.model.AssignableDeviceUiModel
import com.vibedevs3.netnest.core.ui.text.UiText
import com.vibedevs3.netnest.domain.device.model.Device
import com.vibedevs3.netnest.domain.device.usecase.ObserveDevicesUseCase
import com.vibedevs3.netnest.domain.device.usecase.UpdateDeviceUseCase
import com.vibedevs3.netnest.domain.policy.model.Policy
import com.vibedevs3.netnest.domain.policy.usecase.AddPolicyRuleUseCase
import com.vibedevs3.netnest.domain.policy.usecase.CreatePolicyUseCase
import com.vibedevs3.netnest.domain.policy.usecase.DeletePolicyRuleUseCase
import com.vibedevs3.netnest.domain.policy.usecase.ObservePoliciesUseCase
import com.vibedevs3.netnest.domain.policy.usecase.SyncPoliciesUseCase
import com.vibedevs3.netnest.domain.profile.model.Profile
import com.vibedevs3.netnest.domain.profile.usecase.DeleteProfileUseCase
import com.vibedevs3.netnest.domain.profile.usecase.ObserveProfileUseCase
import com.vibedevs3.netnest.domain.profile.usecase.UpdateProfileUseCase
import com.vibedevs3.netnest.domain.schedule.model.Schedule
import com.vibedevs3.netnest.domain.schedule.usecase.CreateScheduleUseCase
import com.vibedevs3.netnest.domain.schedule.usecase.DeleteScheduleUseCase
import com.vibedevs3.netnest.domain.schedule.usecase.ObserveSchedulesUseCase
import com.vibedevs3.netnest.domain.schedule.usecase.PauseScheduleUseCase
import com.vibedevs3.netnest.domain.schedule.usecase.ResumeScheduleUseCase
import com.vibedevs3.netnest.domain.schedule.usecase.SyncSchedulesUseCase
import com.vibedevs3.netnest.domain.schedule.usecase.ToggleScheduleUseCase
import com.vibedevs3.netnest.feature.profiles.model.ChildProfileEvent
import com.vibedevs3.netnest.feature.profiles.model.ChildProfileUiState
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

private data class ChildCombinedData(
    val profile: Profile?,
    val assigned: List<Device>,
    val allDevices: List<Device>,
    val policy: Policy?,
    val schedules: List<Schedule>
)

@HiltViewModel
class ChildProfileViewModel @Inject constructor(
    private val observeProfileUseCase: ObserveProfileUseCase,
    private val observeDevicesUseCase: ObserveDevicesUseCase,
    private val observePoliciesUseCase: ObservePoliciesUseCase,
    private val observeSchedulesUseCase: ObserveSchedulesUseCase,
    private val syncPoliciesUseCase: SyncPoliciesUseCase,
    private val syncSchedulesUseCase: SyncSchedulesUseCase,
    private val createPolicyUseCase: CreatePolicyUseCase,
    private val updateProfileUseCase: UpdateProfileUseCase,
    private val deleteProfileUseCase: DeleteProfileUseCase,
    private val updateDeviceUseCase: UpdateDeviceUseCase,
    private val addPolicyRuleUseCase: AddPolicyRuleUseCase,
    private val deletePolicyRuleUseCase: DeletePolicyRuleUseCase,
    private val createScheduleUseCase: CreateScheduleUseCase,
    private val deleteScheduleUseCase: DeleteScheduleUseCase,
    private val toggleScheduleUseCase: ToggleScheduleUseCase,
    private val pauseScheduleUseCase: PauseScheduleUseCase,
    private val resumeScheduleUseCase: ResumeScheduleUseCase,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val profileId: Int = savedStateHandle.get<Int>("profileId") ?: 0

    private val _uiState = MutableStateFlow(ChildProfileUiState(profileId = profileId))
    val uiState: StateFlow<ChildProfileUiState> = _uiState.asStateFlow()

    private val _events = Channel<ChildProfileEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        syncInitialData()
        if (profileId > 0) {
            observeChildData(profileId)
        }
    }

    private fun syncInitialData() {
        viewModelScope.launch {
            try {
                syncPoliciesUseCase()
            } catch (_: Exception) {}
            try {
                syncSchedulesUseCase()
            } catch (_: Exception) {}
        }
    }

    fun initProfileId(id: Int) {
        if (profileId == 0 && id > 0) {
            _uiState.update { it.copy(profileId = id) }
            syncInitialData()
            observeChildData(id)
        }
    }

    private fun observeChildData(id: Int) {
        viewModelScope.launch {
            combine(
                observeProfileUseCase(id),
                observeDevicesUseCase(),
                observePoliciesUseCase(),
                observeSchedulesUseCase()
            ) { profile, devices, policies, schedules ->
                val assigned = devices.filter { it.profileId == id }
                val childPolicy = if (profile?.policyId != null) {
                    policies.find { it.id == profile.policyId }
                } else {
                    policies.firstOrNull()
                }
                val childSchedules = schedules.filter {
                    (profile?.policyId != null && it.policyId == profile.policyId) ||
                            (childPolicy != null && it.policyId == childPolicy.id)
                }
                ChildCombinedData(profile, assigned, devices, childPolicy, childSchedules)
            }.collect { data ->
                _uiState.update { current ->
                    val preservedSelections = current.assignableDevices
                        .filter { it.isSelected }.map { it.id }.toSet()
                    val assignable = data.allDevices.map { dev ->
                        AssignableDeviceUiModel(
                            id = dev.id,
                            name = dev.customName?.ifBlank { null } ?: dev.name,
                            ipAddress = dev.ipAddress ?: "Unknown IP",
                            macAddress = dev.networkIdentifier,
                            category = dev.deviceCategory,
                            connectedTime = "",
                            isConnected = dev.enabled,
                            currentProfileName = null,
                            isSelected = if (preservedSelections.isNotEmpty()) {
                                dev.id in preservedSelections
                            } else {
                                dev.profileId == data.profile?.id
                            }
                        )
                    }
                    current.copy(
                        profileId = id,
                        profile = data.profile,
                        assignedDevices = data.assigned,
                        policy = data.policy,
                        schedules = data.schedules,
                        assignableDevices = assignable,
                        isLoading = false
                    )
                }
            }
        }
    }

    fun toggleProtection(isProtected: Boolean) {
        val currentProfile = _uiState.value.profile ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingProtection = true) }
            val result = updateProfileUseCase(
                id = currentProfile.id,
                enabled = isProtected
            )
            if (result.isFailure) {
                _events.send(ChildProfileEvent.ShowMessage(UiText.DynamicString("Failed to update protection status")))
            }
            _uiState.update { it.copy(isUpdatingProtection = false) }
        }
    }

    // --- Edit profile ---

    fun openEditDialog() {
        _uiState.update { it.copy(showEditDialog = true) }
    }

    fun dismissEditDialog() {
        _uiState.update { it.copy(showEditDialog = false) }
    }

    fun openAssignDevicesDialog() {
        val assignedIds = _uiState.value.assignedDevices.map { it.id }.toSet()
        _uiState.update { current ->
            val updated = current.assignableDevices.map { dev ->
                dev.copy(isSelected = dev.id in assignedIds)
            }
            current.copy(
                assignableDevices = updated,
                showAssignDevicesDialog = true
            )
        }
    }

    fun dismissAssignDevicesDialog() {
        _uiState.update { it.copy(showAssignDevicesDialog = false) }
    }

    fun saveDeviceAssignments() {
        val currentProfile = _uiState.value.profile ?: return
        val newlySelected = _uiState.value.assignableDevices
            .filter { it.isSelected }
            .map { it.id }
            .toSet()
        val previouslyAssigned = _uiState.value.assignedDevices
            .map { it.id }
            .toSet()

        viewModelScope.launch {
            _uiState.update { it.copy(isSyncingDevices = true) }
            var hasFailure = false
            (previouslyAssigned - newlySelected).forEach { devId ->
                val res = updateDeviceUseCase(id = devId, profileId = null)
                if (res.isFailure) hasFailure = true
            }
            (newlySelected - previouslyAssigned).forEach { devId ->
                val res = updateDeviceUseCase(id = devId, profileId = currentProfile.id)
                if (res.isFailure) hasFailure = true
            }
            _uiState.update { it.copy(isSyncingDevices = false, showAssignDevicesDialog = false) }
            if (hasFailure) {
                _events.send(ChildProfileEvent.ShowMessage(UiText.DynamicString("Failed to update some device assignments")))
            } else {
                _events.send(ChildProfileEvent.ShowMessage(UiText.DynamicString("Devices updated successfully")))
            }
        }
    }

    fun onToggleAssignableDevice(deviceId: Int) {
        _uiState.update { current ->
            val updated = current.assignableDevices.map { dev ->
                if (dev.id == deviceId) dev.copy(isSelected = !dev.isSelected) else dev
            }
            current.copy(assignableDevices = updated)
        }
    }

    fun onClearAllAssignableDevices() {
        _uiState.update { current ->
            val updated = current.assignableDevices.map { it.copy(isSelected = false) }
            current.copy(assignableDevices = updated)
        }
    }

    fun updateProfile(name: String, ageStage: String, selectedDeviceIds: List<Int>, avatarKey: String?) {
        val currentProfile = _uiState.value.profile ?: return
        val trimmedName = name.trim()
        if (trimmedName.isBlank()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingProfile = true) }
            val descriptionWithAvatar = KidAvatarHelper.buildDescription(avatarKey, ageStage)
            val result = updateProfileUseCase(
                id = currentProfile.id,
                name = trimmedName,
                description = descriptionWithAvatar
            )
            if (result.isSuccess) {
                // Update device assignments: unassign old, assign new
                val previouslyAssigned = _uiState.value.assignedDevices.map { it.id }.toSet()
                val newlySelected = selectedDeviceIds.toSet()
                (previouslyAssigned - newlySelected).forEach { updateDeviceUseCase(id = it, profileId = null) }
                (newlySelected - previouslyAssigned).forEach { updateDeviceUseCase(id = it, profileId = currentProfile.id) }
                _uiState.update { it.copy(isUpdatingProfile = false, showEditDialog = false) }
                _events.send(ChildProfileEvent.ShowMessage(UiText.DynamicString("Profile updated successfully")))
            } else {
                _uiState.update { it.copy(isUpdatingProfile = false) }
                _events.send(ChildProfileEvent.ShowMessage(UiText.DynamicString("Failed to update profile")))
            }
        }
    }

    // --- Delete profile ---

    fun openDeleteDialog() {
        _uiState.update { it.copy(showDeleteDialog = true) }
    }

    fun dismissDeleteDialog() {
        _uiState.update { it.copy(showDeleteDialog = false) }
    }

    fun confirmDelete() {
        val currentProfile = _uiState.value.profile ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isDeleting = true) }
            val result = deleteProfileUseCase(id = currentProfile.id)
            _uiState.update { it.copy(isDeleting = false, showDeleteDialog = false) }
            if (result.isSuccess) {
                _events.send(ChildProfileEvent.NavigateBack)
            } else {
                _events.send(ChildProfileEvent.ShowMessage(UiText.DynamicString("Failed to delete profile")))
            }
        }
    }

    // --- Policy rules ---

    private suspend fun ensurePolicy(): Policy? {
        val currentProfile = _uiState.value.profile
        val targetProfileId = currentProfile?.id ?: profileId

        val existingPolicy = _uiState.value.policy
        if (existingPolicy != null) {
            if (currentProfile != null && currentProfile.policyId == null && targetProfileId > 0) {
                updateProfileUseCase(id = targetProfileId, policyId = existingPolicy.id)
            }
            return existingPolicy
        }

        try {
            syncPoliciesUseCase()
        } catch (_: Exception) {}

        val policyAfterSync = _uiState.value.policy
        if (policyAfterSync != null) {
            if (currentProfile != null && currentProfile.policyId == null && targetProfileId > 0) {
                updateProfileUseCase(id = targetProfileId, policyId = policyAfterSync.id)
            }
            return policyAfterSync
        }

        val profileName = currentProfile?.name?.ifBlank { null }
            ?: _uiState.value.childName.ifBlank { "Child" }
        val createResult = createPolicyUseCase(
            name = "$profileName Policy",
            safeSearch = false,
            safeBrowsing = false,
            parentalControl = true
        )

        val createdPolicy = createResult.getOrNull()
        if (createdPolicy != null) {
            if (targetProfileId > 0) {
                updateProfileUseCase(id = targetProfileId, policyId = createdPolicy.id)
            }
            _uiState.update { it.copy(policy = createdPolicy) }
            return createdPolicy
        }

        return null
    }

    fun toggleCategory(category: String, shouldBlock: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingRule = true) }
            val currentPolicy = ensurePolicy()
            if (currentPolicy == null) {
                _uiState.update { it.copy(isSavingRule = false) }
                _events.send(ChildProfileEvent.ShowMessage(UiText.DynamicString("Failed to configure policy")))
                return@launch
            }
            val target = category.lowercase()
            val existingRule = currentPolicy.rules.find {
                it.type.equals("CATEGORY", ignoreCase = true) &&
                        it.target.equals(target, ignoreCase = true)
            }
            if (existingRule != null) {
                if (shouldBlock) {
                    deletePolicyRuleUseCase(existingRule.id)
                    addPolicyRuleUseCase(currentPolicy.id, "CATEGORY", target, "BLOCK")
                } else {
                    deletePolicyRuleUseCase(existingRule.id)
                }
            } else if (shouldBlock) {
                addPolicyRuleUseCase(currentPolicy.id, "CATEGORY", target, "BLOCK")
            }
            _uiState.update { it.copy(isSavingRule = false) }
        }
    }

    fun toggleService(serviceKey: String, shouldBlock: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingRule = true) }
            val currentPolicy = ensurePolicy()
            if (currentPolicy == null) {
                _uiState.update { it.copy(isSavingRule = false) }
                _events.send(ChildProfileEvent.ShowMessage(UiText.DynamicString("Failed to configure policy")))
                return@launch
            }
            val target = serviceKey.lowercase()
            val existingRule = currentPolicy.rules.find {
                it.type.equals("SERVICE", ignoreCase = true) &&
                        it.target.equals(target, ignoreCase = true)
            }
            if (existingRule != null) {
                if (shouldBlock) {
                    deletePolicyRuleUseCase(existingRule.id)
                    addPolicyRuleUseCase(currentPolicy.id, "SERVICE", target, "BLOCK")
                } else {
                    deletePolicyRuleUseCase(existingRule.id)
                }
            } else if (shouldBlock) {
                addPolicyRuleUseCase(currentPolicy.id, "SERVICE", target, "BLOCK")
            }
            _uiState.update { it.copy(isSavingRule = false) }
        }
    }

    fun openAddDomainRuleDialog() {
        _uiState.update { it.copy(showAddDomainRuleDialog = true) }
    }

    fun dismissAddDomainRuleDialog() {
        _uiState.update { it.copy(showAddDomainRuleDialog = false) }
    }

    fun addDomainRule(domain: String, isBlock: Boolean) {
        val normalized = domain.trim().lowercase()
            .removePrefix("https://")
            .removePrefix("http://")
            .substringBefore("/")
            .trim()
        if (normalized.isBlank()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSavingRule = true) }
            val currentPolicy = ensurePolicy()
            if (currentPolicy == null) {
                _uiState.update { it.copy(isSavingRule = false) }
                _events.send(ChildProfileEvent.ShowMessage(UiText.DynamicString("Failed to configure policy for this profile")))
                return@launch
            }
            val action = if (isBlock) "BLOCK" else "ALLOW"
            val result = addPolicyRuleUseCase(currentPolicy.id, "DOMAIN", normalized, action)
            if (result.isFailure) {
                _events.send(ChildProfileEvent.ShowMessage(UiText.DynamicString(result.exceptionOrNull()?.message ?: "Failed to add rule")))
            }
            _uiState.update { it.copy(isSavingRule = false, showAddDomainRuleDialog = false) }
        }
    }

    fun deleteRule(ruleId: Int) {
        viewModelScope.launch {
            deletePolicyRuleUseCase(ruleId)
        }
    }

    // --- Schedules ---

    fun openAddScheduleDialog() {
        _uiState.update { it.copy(showAddScheduleDialog = true) }
    }

    fun dismissAddScheduleDialog() {
        _uiState.update { it.copy(showAddScheduleDialog = false) }
    }

    fun addSchedule(name: String, startTime: String, endTime: String, days: String) {
        val trimmedName = name.trim()
        if (trimmedName.isBlank()) return
        val currentProfileId = _uiState.value.profileId
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingSchedule = true) }
            val currentPolicy = ensurePolicy()
            if (currentPolicy == null) {
                _uiState.update { it.copy(isSavingSchedule = false) }
                _events.send(ChildProfileEvent.ShowMessage(UiText.DynamicString("Failed to configure policy for schedule")))
                return@launch
            }
            val result = createScheduleUseCase(
                name = trimmedName,
                policyId = currentPolicy.id,
                days = days,
                startTime = startTime,
                endTime = endTime,
                targetProfileId = currentProfileId
            )
            if (result.isFailure) {
                _events.send(ChildProfileEvent.ShowMessage(UiText.DynamicString(result.exceptionOrNull()?.message ?: "Failed to create schedule")))
            }
            _uiState.update { it.copy(isSavingSchedule = false, showAddScheduleDialog = false) }
        }
    }

    fun toggleSchedule(scheduleId: Int, enabled: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(isTogglingScheduleId = scheduleId) }
            toggleScheduleUseCase(scheduleId, enabled)
            _uiState.update { it.copy(isTogglingScheduleId = null) }
        }
    }

    fun deleteSchedule(scheduleId: Int) {
        viewModelScope.launch {
            deleteScheduleUseCase(scheduleId)
        }
    }

    fun grantBonusTime(scheduleId: Int, durationMinutes: Int = 30) {
        viewModelScope.launch {
            _uiState.update { it.copy(isPausingScheduleId = scheduleId) }
            val result = pauseScheduleUseCase(scheduleId, durationMinutes)
            _uiState.update { it.copy(isPausingScheduleId = null) }
            if (result.isSuccess) {
                _events.send(ChildProfileEvent.ShowMessage(UiText.DynamicString("Granted $durationMinutes min bonus time")))
            } else {
                _events.send(ChildProfileEvent.ShowMessage(UiText.DynamicString(result.exceptionOrNull()?.message ?: "Failed to grant bonus time")))
            }
        }
    }

    fun resumeScheduleProtection(scheduleId: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isPausingScheduleId = scheduleId) }
            val result = resumeScheduleUseCase(scheduleId)
            _uiState.update { it.copy(isPausingScheduleId = null) }
            if (result.isSuccess) {
                _events.send(ChildProfileEvent.ShowMessage(UiText.DynamicString("Schedule protection resumed")))
            } else {
                _events.send(ChildProfileEvent.ShowMessage(UiText.DynamicString(result.exceptionOrNull()?.message ?: "Failed to resume schedule")))
            }
        }
    }
}
