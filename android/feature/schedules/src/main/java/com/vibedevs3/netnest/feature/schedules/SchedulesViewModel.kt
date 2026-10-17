package com.vibedevs3.netnest.feature.schedules

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vibedevs3.netnest.core.ui.text.UiText
import com.vibedevs3.netnest.domain.auth.repository.AppSettingsRepository
import com.vibedevs3.netnest.domain.policy.usecase.ObservePoliciesUseCase
import com.vibedevs3.netnest.domain.schedule.usecase.CreateScheduleUseCase
import com.vibedevs3.netnest.domain.schedule.usecase.DeleteScheduleUseCase
import com.vibedevs3.netnest.domain.schedule.usecase.ObserveSchedulesUseCase
import com.vibedevs3.netnest.domain.schedule.usecase.PauseScheduleUseCase
import com.vibedevs3.netnest.domain.schedule.usecase.ResumeScheduleUseCase
import com.vibedevs3.netnest.domain.schedule.usecase.SyncSchedulesUseCase
import com.vibedevs3.netnest.domain.schedule.usecase.ToggleScheduleUseCase
import com.vibedevs3.netnest.domain.schedule.usecase.UpdateScheduleUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.TimeZone
import javax.inject.Inject

@HiltViewModel
class SchedulesViewModel @Inject constructor(
    private val appSettingsRepository: AppSettingsRepository,
    private val observeSchedulesUseCase: ObserveSchedulesUseCase,
    private val observePoliciesUseCase: ObservePoliciesUseCase,
    private val syncSchedulesUseCase: SyncSchedulesUseCase,
    private val createScheduleUseCase: CreateScheduleUseCase,
    private val updateScheduleUseCase: UpdateScheduleUseCase,
    private val deleteScheduleUseCase: DeleteScheduleUseCase,
    private val toggleScheduleUseCase: ToggleScheduleUseCase,
    private val pauseScheduleUseCase: PauseScheduleUseCase,
    private val resumeScheduleUseCase: ResumeScheduleUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(SchedulesUiState())
    val uiState: StateFlow<SchedulesUiState> = _uiState.asStateFlow()

    private val _events = Channel<SchedulesEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        observeBoxConnection()
        observeData()
    }

    private fun observeBoxConnection() {
        viewModelScope.launch {
            appSettingsRepository.boxBaseUrl.collect { result ->
                val configuredUrl = result.getOrNull()
                val isConnected = !configuredUrl.isNullOrBlank()
                _uiState.update { it.copy(isBoxConnected = isConnected) }

                if (isConnected) {
                    refreshSchedules()
                }
            }
        }
    }

    private fun observeData() {
        viewModelScope.launch {
            combine(
                observeSchedulesUseCase(),
                observePoliciesUseCase()
            ) { schedules, policies ->
                val defaultPolicyId = policies.firstOrNull()?.id ?: 1
                val uiModels = schedules.map { it.toUiModel(policies) }
                _uiState.update { current ->
                    current.copy(
                        isLoading = false,
                        schedules = uiModels,
                        availablePolicies = policies,
                        formPolicyId = if (current.formPolicyId == 0) defaultPolicyId else current.formPolicyId
                    )
                }
            }.collect {}
        }
    }

    fun refreshSchedules() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true, errorMessage = null) }
            val result = syncSchedulesUseCase()
            _uiState.update { current ->
                current.copy(
                    isRefreshing = false,
                    isOffline = result.isFailure,
                    errorMessage = if (result.isFailure && current.schedules.isEmpty()) {
                        UiText.StringResource(R.string.schedules_error_sync_failed)
                    } else null
                )
            }
        }
    }

    fun toggleSchedule(schedule: ScheduleUiModel, enabled: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(togglingScheduleId = schedule.id) }
            val result = toggleScheduleUseCase(schedule.id, enabled)
            _uiState.update { it.copy(togglingScheduleId = null) }
            if (result.isSuccess) {
                val msgRes = if (enabled) R.string.schedules_success_enabled else R.string.schedules_success_disabled
                _events.send(SchedulesEvent.ShowMessage(UiText.StringResource(msgRes)))
            } else {
                _events.send(SchedulesEvent.ShowMessage(UiText.StringResource(R.string.schedules_error_toggle_failed)))
            }
        }
    }

    fun openCreateDialog() {
        val defaultPolicy = _uiState.value.availablePolicies.firstOrNull()?.id ?: 1
        _uiState.update {
            it.copy(
                isFormOpen = true,
                editingScheduleId = null,
                formName = "",
                formPolicyId = defaultPolicy,
                formDays = setOf(0, 1, 2, 3, 4), // Mon-Fri default
                formStartTime = "21:00",
                formEndTime = "07:00",
                formNameError = null
            )
        }
    }

    fun openEditDialog(schedule: ScheduleUiModel) {
        _uiState.update {
            it.copy(
                isFormOpen = true,
                editingScheduleId = schedule.id,
                formName = schedule.name,
                formPolicyId = schedule.policyId,
                formDays = schedule.activeDays,
                formStartTime = schedule.startTime,
                formEndTime = schedule.endTime,
                formNameError = null
            )
        }
    }

    fun closeFormDialog() {
        _uiState.update { it.copy(isFormOpen = false, formNameError = null) }
    }

    fun onFormNameChange(name: String) {
        _uiState.update { it.copy(formName = name, formNameError = null) }
    }

    fun onFormPolicyChange(policyId: Int) {
        _uiState.update { it.copy(formPolicyId = policyId) }
    }

    fun onFormDayToggle(dayIndex: Int) {
        _uiState.update { current ->
            val updatedDays = current.formDays.toMutableSet()
            if (updatedDays.contains(dayIndex)) {
                if (updatedDays.size > 1) { // Prevent unchecking all days
                    updatedDays.remove(dayIndex)
                }
            } else {
                updatedDays.add(dayIndex)
            }
            current.copy(formDays = updatedDays)
        }
    }

    fun onFormStartTimeChange(time: String) {
        _uiState.update { it.copy(formStartTime = time) }
    }

    fun onFormEndTimeChange(time: String) {
        _uiState.update { it.copy(formEndTime = time) }
    }

    fun onFormDaysSelect(days: Set<Int>) {
        if (days.isNotEmpty()) {
            _uiState.update { it.copy(formDays = days) }
        }
    }

    fun applyPresetToForm(presetName: String, days: Set<Int>, startTime: String, endTime: String) {
        _uiState.update {
            it.copy(
                formName = presetName,
                formDays = days,
                formStartTime = startTime,
                formEndTime = endTime,
                formNameError = null
            )
        }
    }

    fun submitForm() {
        val state = _uiState.value
        val trimmedName = state.formName.trim()
        if (trimmedName.isBlank()) {
            _uiState.update { it.copy(formNameError = UiText.StringResource(R.string.schedules_form_error_name_empty)) }
            return
        }

        val daysString = state.formDays.sorted().joinToString(",")
        val timezone = try {
            TimeZone.getDefault().id
        } catch (_: Exception) {
            "UTC"
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            val editingId = state.editingScheduleId
            val result = if (editingId != null) {
                updateScheduleUseCase(
                    id = editingId,
                    name = trimmedName,
                    policyId = state.formPolicyId,
                    days = daysString,
                    startTime = state.formStartTime,
                    endTime = state.formEndTime,
                    timezone = timezone
                )
            } else {
                createScheduleUseCase(
                    name = trimmedName,
                    policyId = state.formPolicyId,
                    days = daysString,
                    startTime = state.formStartTime,
                    endTime = state.formEndTime,
                    timezone = timezone,
                    enabled = true
                )
            }

            _uiState.update { it.copy(isSubmitting = false) }
            if (result.isSuccess) {
                closeFormDialog()
                val msgRes = if (editingId != null) R.string.schedules_success_updated else R.string.schedules_success_created
                _events.send(SchedulesEvent.ShowMessage(UiText.StringResource(msgRes)))
            } else {
                _events.send(SchedulesEvent.ShowMessage(UiText.StringResource(R.string.schedules_error_save_failed)))
            }
        }
    }

    fun applyPreset(presetType: String) {
        val defaultPolicyId = _uiState.value.availablePolicies.firstOrNull()?.id ?: 1
        val timezone = try {
            TimeZone.getDefault().id
        } catch (_: Exception) {
            "UTC"
        }

        val (name, days, start, end) = when (presetType) {
            "bedtime" -> Quadruple("Bedtime Downtime", "0,1,2,3,4,5,6", "21:30", "07:00")
            "study" -> Quadruple("School & Study Hours", "0,1,2,3,4", "08:30", "15:30")
            else -> return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val result = createScheduleUseCase(
                name = name,
                policyId = defaultPolicyId,
                days = days,
                startTime = start,
                endTime = end,
                timezone = timezone,
                enabled = true
            )
            _uiState.update { it.copy(isLoading = false) }
            if (result.isSuccess) {
                _events.send(SchedulesEvent.ShowMessage(UiText.StringResource(R.string.schedules_success_created)))
            } else {
                _events.send(SchedulesEvent.ShowMessage(UiText.StringResource(R.string.schedules_error_save_failed)))
            }
        }
    }

    fun requestDeleteSchedule(schedule: ScheduleUiModel) {
        _uiState.update { it.copy(scheduleToDelete = schedule) }
    }

    fun dismissDeleteSchedule() {
        _uiState.update { it.copy(scheduleToDelete = null) }
    }

    fun confirmDeleteSchedule() {
        val schedule = _uiState.value.scheduleToDelete ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(scheduleToDelete = null) }
            val result = deleteScheduleUseCase(schedule.id)
            if (result.isSuccess) {
                _events.send(SchedulesEvent.ShowMessage(UiText.StringResource(R.string.schedules_success_deleted)))
            } else {
                _events.send(SchedulesEvent.ShowMessage(UiText.StringResource(R.string.schedules_error_delete_failed)))
            }
        }
    }

    fun openPauseDialog(schedule: ScheduleUiModel) {
        _uiState.update { it.copy(scheduleToPause = schedule) }
    }

    fun dismissPauseDialog() {
        _uiState.update { it.copy(scheduleToPause = null) }
    }

    fun confirmPauseSchedule(scheduleId: Int, durationMinutes: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isPausingSchedule = true) }
            val result = pauseScheduleUseCase(scheduleId, durationMinutes)
            _uiState.update { it.copy(isPausingSchedule = false, scheduleToPause = null) }
            if (result.isSuccess) {
                _events.send(SchedulesEvent.ShowMessage(UiText.StringResource(R.string.schedules_success_paused)))
            } else {
                _events.send(SchedulesEvent.ShowMessage(UiText.StringResource(R.string.schedules_error_pause_failed)))
            }
        }
    }

    fun resumeSchedule(scheduleId: Int) {
        viewModelScope.launch {
            val result = resumeScheduleUseCase(scheduleId)
            if (result.isSuccess) {
                _events.send(SchedulesEvent.ShowMessage(UiText.StringResource(R.string.schedules_success_resumed)))
            } else {
                _events.send(SchedulesEvent.ShowMessage(UiText.StringResource(R.string.schedules_error_resume_failed)))
            }
        }
    }

    private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
}
