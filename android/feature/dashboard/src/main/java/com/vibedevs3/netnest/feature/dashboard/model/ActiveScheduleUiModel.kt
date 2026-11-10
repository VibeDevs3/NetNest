package com.vibedevs3.netnest.feature.dashboard.model

/**
 * A schedule that is in effect or turned on.
 *
 * Surfaced on the Home screen in the Active Schedules section.
 * [windowLabel] is pre-formatted ("9:00 PM – 7:00 AM") so the UI
 * does not re-parse time strings per recomposition.
 *
 * @property timezone IANA zone the window is evaluated in, shown when it differs
 * from the phone's zone so a parent is never surprised by an offset.
 */
data class ActiveScheduleUiModel(
    val id: Int,
    val name: String,
    val windowLabel: String,
    val timezone: String = "UTC",
    val isCrossMidnight: Boolean = false,
    val targetSummary: String = "",
    val isBedtime: Boolean = true,
    val isEnabled: Boolean = true,
    val childName: String? = null,
    val childId: Int? = null,
    val childAvatarUrl: String? = null,
    val activeDaysSet: Set<Int> = emptySet(),
    val daysSummary: String = "",
    val startTime: String = "",
    val endTime: String = "",
    val isPaused: Boolean = false,
    val pausedUntil: Long? = null
)
