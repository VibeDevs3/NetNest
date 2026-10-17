package com.vibedevs3.netnest.feature.schedules

import com.vibedevs3.netnest.core.ui.text.UiText
import com.vibedevs3.netnest.domain.policy.model.Policy

/**
 * UI State for the Schedules & Downtime screen.
 */
data class SchedulesUiState(
    val isBoxConnected: Boolean = true,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isOffline: Boolean = false,
    val errorMessage: UiText? = null,
    val schedules: List<ScheduleUiModel> = emptyList(),
    val availablePolicies: List<Policy> = emptyList(),

    // Form modal state
    val isFormOpen: Boolean = false,
    val editingScheduleId: Int? = null,
    val formName: String = "",
    val formPolicyId: Int = 0,
    val formDays: Set<Int> = setOf(0, 1, 2, 3, 4), // Default Mon-Fri
    val formStartTime: String = "21:00",
    val formEndTime: String = "07:00",
    val formNameError: UiText? = null,
    val isSubmitting: Boolean = false,

    // Toggling state (stores schedule ID currently being toggled)
    val togglingScheduleId: Int? = null,

    // Delete confirmation state
    val scheduleToDelete: ScheduleUiModel? = null,

    // Pause duration override state
    val scheduleToPause: ScheduleUiModel? = null,
    val isPausingSchedule: Boolean = false
) {
    val isContent: Boolean get() = !isLoading && isBoxConnected && schedules.isNotEmpty()
    val isEmpty: Boolean get() = !isLoading && isBoxConnected && schedules.isEmpty() && errorMessage == null
    val isEditing: Boolean get() = editingScheduleId != null

    /**
     * Determines whether the form's current start & end time crosses midnight.
     */
    val isFormCrossMidnight: Boolean
        get() {
            val startParts = formStartTime.split(':').mapNotNull { it.toIntOrNull() }
            val endParts = formEndTime.split(':').mapNotNull { it.toIntOrNull() }
            if (startParts.size < 2 || endParts.size < 2) return false
            val startMin = startParts[0] * 60 + startParts[1]
            val endMin = endParts[0] * 60 + endParts[1]
            return startMin >= endMin
        }
}

/**
 * One-off events for Schedules screen.
 */
sealed interface SchedulesEvent {
    data object NavigateToConnectBox : SchedulesEvent
    data class ShowMessage(val message: UiText) : SchedulesEvent
}
