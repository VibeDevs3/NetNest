package com.vibedevs3.netnest.feature.profiles

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vibedevs3.netnest.core.ui.text.UiText
import com.vibedevs3.netnest.domain.device.model.Device
import com.vibedevs3.netnest.domain.device.usecase.ObserveDevicesUseCase
import com.vibedevs3.netnest.domain.policy.model.Policy
import com.vibedevs3.netnest.domain.policy.usecase.AddPolicyRuleUseCase
import com.vibedevs3.netnest.domain.policy.usecase.CreatePolicyUseCase
import com.vibedevs3.netnest.domain.policy.usecase.DeletePolicyRuleUseCase
import com.vibedevs3.netnest.domain.policy.usecase.ObservePoliciesUseCase
import com.vibedevs3.netnest.domain.policy.usecase.ObservePolicyUseCase
import com.vibedevs3.netnest.domain.policy.usecase.UpdatePolicyUseCase
import com.vibedevs3.netnest.domain.profile.model.Profile
import com.vibedevs3.netnest.domain.profile.usecase.ObserveProfileUseCase
import com.vibedevs3.netnest.domain.profile.usecase.UpdateProfileUseCase
import com.vibedevs3.netnest.domain.schedule.model.Schedule
import com.vibedevs3.netnest.domain.schedule.usecase.CreateScheduleUseCase
import com.vibedevs3.netnest.domain.schedule.usecase.DeleteScheduleUseCase
import com.vibedevs3.netnest.domain.schedule.usecase.ObserveSchedulesUseCase
import com.vibedevs3.netnest.domain.schedule.usecase.ToggleScheduleUseCase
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
    val policy: Policy?,
    val schedules: List<Schedule>
)

@HiltViewModel
class ChildProfileViewModel @Inject constructor(
    private val observeProfileUseCase: ObserveProfileUseCase,
    private val observeDevicesUseCase: ObserveDevicesUseCase,
    private val observePoliciesUseCase: ObservePoliciesUseCase,
    private val observeSchedulesUseCase: ObserveSchedulesUseCase,
    private val updateProfileUseCase: UpdateProfileUseCase,
    private val updatePolicyUseCase: UpdatePolicyUseCase,
    private val createPolicyUseCase: CreatePolicyUseCase,
    private val addPolicyRuleUseCase: AddPolicyRuleUseCase,
    private val deletePolicyRuleUseCase: DeletePolicyRuleUseCase,
    private val createScheduleUseCase: CreateScheduleUseCase,
    private val deleteScheduleUseCase: DeleteScheduleUseCase,
    private val toggleScheduleUseCase: ToggleScheduleUseCase,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val profileId: Int = savedStateHandle.get<Int>("profileId") ?: 0

    private val _uiState = MutableStateFlow(ChildProfileUiState(profileId = profileId))
    val uiState: StateFlow<ChildProfileUiState> = _uiState.asStateFlow()

    private val _events = Channel<ChildProfileEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        if (profileId > 0) {
            observeChildData(profileId)
        }
    }

    fun initProfileId(id: Int) {
        if (profileId == 0 && id > 0) {
            _uiState.update { it.copy(profileId = id) }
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
                    profile?.policyId != null && it.policyId == profile.policyId
                }
                ChildCombinedData(profile, assigned, childPolicy, childSchedules)
            }.collect { data ->
                _uiState.update {
                    it.copy(
                        profileId = id,
                        profile = data.profile,
                        assignedDevices = data.assigned,
                        policy = data.policy,
                        schedules = data.schedules,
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

    fun toggleCategory(category: String, shouldBlock: Boolean) {
        val currentPolicy = _uiState.value.policy ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingRule = true) }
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

    fun openAddDomainRuleDialog() {
        _uiState.update { it.copy(showAddDomainRuleDialog = true) }
    }

    fun dismissAddDomainRuleDialog() {
        _uiState.update { it.copy(showAddDomainRuleDialog = false) }
    }

    fun addDomainRule(domain: String, isBlock: Boolean) {
        val currentPolicy = _uiState.value.policy ?: return
        val trimmed = domain.trim().lowercase()
        if (trimmed.isBlank()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSavingRule = true) }
            val action = if (isBlock) "BLOCK" else "ALLOW"
            val result = addPolicyRuleUseCase(currentPolicy.id, "DOMAIN", trimmed, action)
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

    fun openAddScheduleDialog() {
        _uiState.update { it.copy(showAddScheduleDialog = true) }
    }

    fun dismissAddScheduleDialog() {
        _uiState.update { it.copy(showAddScheduleDialog = false) }
    }

    fun addSchedule(name: String, startTime: String, endTime: String, days: String) {
        val currentPolicy = _uiState.value.policy ?: return
        val currentProfileId = _uiState.value.profileId
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingSchedule = true) }
            val result = createScheduleUseCase(
                name = name,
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
}
