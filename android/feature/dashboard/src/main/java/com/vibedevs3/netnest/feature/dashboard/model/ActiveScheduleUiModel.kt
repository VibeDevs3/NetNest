package com.vibedevs3.netnest.feature.dashboard.model

/**
 * A schedule that is in effect right now.
 *
 * Only currently-active schedules are surfaced on Home; upcoming ones belong to
 * the Schedules tab. [windowLabel] is pre-formatted ("9:00 PM – 7:00 AM") so the UI
 * does not re-parse time strings per recomposition.
 *
 * @property timezone IANA zone the window is evaluated in, shown when it differs
 * from the phone's zone so a parent is never surprised by an offset.
 */
data class ActiveScheduleUiModel(
    val id: Int,
    val name: String,
    val windowLabel: String,
    val timezone: String,
    val isCrossMidnight: Boolean = false,
    val targetSummary: String = "",
    val isBedtime: Boolean = true,
    val isEnabled: Boolean = true,
    val childName: String? = null,
    val childId: Int? = null,
    val childAvatarUrl: String? = null
)
