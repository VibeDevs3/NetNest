package com.vibedevs3.netnest.feature.schedules

import com.vibedevs3.netnest.domain.policy.model.Policy
import com.vibedevs3.netnest.domain.schedule.model.Schedule

/**
 * Immutable UI model representing an internet downtime / policy schedule.
 */
data class ScheduleUiModel(
    val id: Int,
    val name: String,
    val policyId: Int,
    val policyName: String?,
    val days: String,
    val activeDays: Set<Int>,
    val startTime: String,
    val endTime: String,
    val timezone: String,
    val enabled: Boolean,
    val isCrossMidnight: Boolean
) {
    /**
     * Formats start and end times into a clean display window: e.g. "21:00 – 07:00".
     */
    val formattedTimeWindow: String
        get() = "${formatTime(startTime)} – ${formatTime(endTime)}"

    private fun formatTime(raw: String): String {
        val parts = raw.split(':')
        return if (parts.size >= 2) "${parts[0]}:${parts[1]}" else raw
    }
}

/**
 * Maps domain [Schedule] to [ScheduleUiModel].
 */
fun Schedule.toUiModel(policies: List<Policy>): ScheduleUiModel {
    val matchedPolicy = policies.find { it.id == policyId }
    return ScheduleUiModel(
        id = id,
        name = name,
        policyId = policyId,
        policyName = matchedPolicy?.name,
        days = days,
        activeDays = activeDaysSet,
        startTime = startTime,
        endTime = endTime,
        timezone = timezone,
        enabled = enabled,
        isCrossMidnight = isCrossMidnight
    )
}
