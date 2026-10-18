package com.vibedevs3.netnest.feature.schedules

import com.vibedevs3.netnest.domain.policy.model.Policy
import com.vibedevs3.netnest.domain.schedule.model.Schedule

/**
 * Classification of active days pattern for parent-friendly displays.
 */
enum class ActiveDaysType {
    EVERY_DAY,
    WEEKDAYS,
    WEEKENDS,
    CUSTOM
}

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
    val isCrossMidnight: Boolean,
    val pausedUntil: Long? = null
) {
    /**
     * Identifies the schedule's day recurrence pattern.
     */
    val activeDaysType: ActiveDaysType
        get() = when (activeDays) {
            setOf(0, 1, 2, 3, 4, 5, 6) -> ActiveDaysType.EVERY_DAY
            setOf(0, 1, 2, 3, 4) -> ActiveDaysType.WEEKDAYS
            setOf(5, 6) -> ActiveDaysType.WEEKENDS
            else -> ActiveDaysType.CUSTOM
        }

    /**
     * Formatted start time e.g. "21:30".
     */
    val formattedStartTime: String
        get() = formatTime(startTime)

    /**
     * Formatted end time e.g. "07:00".
     */
    val formattedEndTime: String
        get() = formatTime(endTime)

    /**
     * Determines whether this schedule is currently paused by parent override.
     */
    val isPaused: Boolean
        get() = pausedUntil != null && pausedUntil > System.currentTimeMillis()

    /**
     * Formats paused until time in local HH:mm format.
     */
    val formattedPausedUntil: String?
        get() {
            if (!isPaused || pausedUntil == null) return null
            return try {
                val instant = java.time.Instant.ofEpochMilli(pausedUntil)
                val zdt = instant.atZone(java.time.ZoneId.systemDefault())
                java.time.format.DateTimeFormatter.ofPattern("HH:mm").format(zdt)
            } catch (_: Exception) {
                null
            }
        }

    /**
     * Formats start and end times into a clean display window: e.g. "21:00 – 07:00".
     */
    val formattedTimeWindow: String
        get() = "${formatTime(startTime)} – ${formatTime(endTime)}"

    /**
     * Determines whether this schedule is currently in effect right now.
     */
    val isCurrentlyActive: Boolean
        get() {
            if (!enabled || isPaused) return false
            val startParts = startTime.split(':').mapNotNull { it.toIntOrNull() }
            val endParts = endTime.split(':').mapNotNull { it.toIntOrNull() }
            if (startParts.size < 2 || endParts.size < 2) return false

            return try {
                val now = java.time.LocalTime.now()
                val today = (java.time.LocalDate.now().dayOfWeek.value - 1) // 0 = Monday, 6 = Sunday
                val start = java.time.LocalTime.of(startParts[0], startParts[1])
                val end = java.time.LocalTime.of(endParts[0], endParts[1])

                if (!isCrossMidnight) {
                    today in activeDays && now >= start && now < end
                } else {
                    val yesterday = (today + 6) % 7
                    (today in activeDays && now >= start) || (yesterday in activeDays && now < end)
                }
            } catch (_: Exception) {
                false
            }
        }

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
        isCrossMidnight = isCrossMidnight,
        pausedUntil = pausedUntil
    )
}
