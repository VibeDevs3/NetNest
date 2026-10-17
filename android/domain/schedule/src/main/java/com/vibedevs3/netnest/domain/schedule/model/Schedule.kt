package com.vibedevs3.netnest.domain.schedule.model

/**
 * Domain entity representing an internet downtime or policy schedule.
 *
 * @property id Unique ID of the schedule.
 * @property name Descriptive name (e.g., "Bedtime Downtime").
 * @property policyId The ID of the policy enforced by this schedule.
 * @property days Comma-separated day indices ("0,1,2,3,4,5,6" where 0=Monday, 6=Sunday).
 * @property startTime Start time in "HH:mm" or "HH:mm:ss" format.
 * @property endTime End time in "HH:mm" or "HH:mm:ss" format.
 * @property timezone IANA timezone ID (e.g., "Asia/Dhaka", "UTC").
 * @property enabled Whether this schedule is active.
 * @property createdAt Timestamp in milliseconds when created.
 * @property updatedAt Timestamp in milliseconds when last updated.
 */
data class Schedule(
    val id: Int,
    val name: String,
    val policyId: Int,
    val days: String,
    val startTime: String,
    val endTime: String,
    val timezone: String = "UTC",
    val enabled: Boolean = true,
    val pausedUntil: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    /**
     * Determines whether the schedule is currently paused by parent override.
     */
    val isPaused: Boolean
        get() = pausedUntil != null && pausedUntil > System.currentTimeMillis()
    /**
     * Set of active day numbers (0 = Monday, ..., 6 = Sunday).
     */
    val activeDaysSet: Set<Int>
        get() = days.split(',')
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 0..6 }
            .toSet()

    /**
     * Determines whether the schedule crosses midnight (e.g. 21:00 to 07:00).
     */
    val isCrossMidnight: Boolean
        get() {
            val startParts = startTime.split(':').mapNotNull { it.toIntOrNull() }
            val endParts = endTime.split(':').mapNotNull { it.toIntOrNull() }
            if (startParts.size < 2 || endParts.size < 2) return false
            val startMinutes = startParts[0] * 60 + startParts[1]
            val endMinutes = endParts[0] * 60 + endParts[1]
            return startMinutes >= endMinutes
        }

    /**
     * Evaluates whether this schedule is currently in effect at the given epoch millisecond timestamp.
     * Takes into account enabled state, pause state, timezone conversion, active days, and cross-midnight blocks.
     */
    fun isCurrentlyActive(nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (!enabled) return false
        if (isPaused) return false

        val zone = try {
            java.time.ZoneId.of(timezone)
        } catch (_: Exception) {
            java.time.ZoneId.of("UTC")
        }

        val localDateTime = java.time.Instant.ofEpochMilli(nowMillis).atZone(zone)
        val currentTime = localDateTime.toLocalTime()
        // Day of week: java.time.DayOfWeek Monday=1, Sunday=7. Our domain convention: 0=Monday, 6=Sunday.
        val currentDay = localDateTime.dayOfWeek.value - 1

        val startParts = startTime.split(':').mapNotNull { it.toIntOrNull() }
        val endParts = endTime.split(':').mapNotNull { it.toIntOrNull() }
        if (startParts.size < 2 || endParts.size < 2) return false
        val start = java.time.LocalTime.of(startParts[0], startParts[1])
        val end = java.time.LocalTime.of(endParts[0], endParts[1])

        val activeDays = activeDaysSet

        return if (!isCrossMidnight) {
            if (currentDay in activeDays) {
                !currentTime.isBefore(start) && currentTime.isBefore(end)
            } else {
                false
            }
        } else {
            if (currentDay in activeDays && !currentTime.isBefore(start)) {
                true
            } else {
                val yesterday = (currentDay + 6) % 7
                yesterday in activeDays && currentTime.isBefore(end)
            }
        }
    }
}
