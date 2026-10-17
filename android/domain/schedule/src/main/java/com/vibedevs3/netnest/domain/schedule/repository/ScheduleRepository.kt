package com.vibedevs3.netnest.domain.schedule.repository

import com.vibedevs3.netnest.domain.schedule.model.Schedule
import kotlinx.coroutines.flow.Flow

/**
 * Repository contract for managing schedules.
 */
interface ScheduleRepository {
    /**
     * Observes all locally cached schedules as a reactive Flow.
     */
    fun observeSchedules(): Flow<List<Schedule>>

    /**
     * Observes a specific schedule by [id].
     */
    fun observeSchedule(id: Int): Flow<Schedule?>

    /**
     * Synchronizes schedules with the NetNest Box API and updates the local Room cache.
     */
    suspend fun syncSchedules(): Result<Unit>

    /**
     * Creates a new schedule on the Box and caches it locally.
     */
    suspend fun createSchedule(
        name: String,
        policyId: Int,
        days: String,
        startTime: String,
        endTime: String,
        timezone: String = "UTC",
        enabled: Boolean = true,
        targetProfileId: Int? = null,
        targetDeviceId: Int? = null
    ): Result<Schedule>

    /**
     * Updates an existing schedule.
     */
    suspend fun updateSchedule(
        id: Int,
        name: String? = null,
        policyId: Int? = null,
        days: String? = null,
        startTime: String? = null,
        endTime: String? = null,
        timezone: String? = null,
        enabled: Boolean? = null,
        targetProfileId: Int? = null,
        targetDeviceId: Int? = null
    ): Result<Schedule>

    /**
     * Deletes a schedule by [id].
     */
    suspend fun deleteSchedule(id: Int): Result<Unit>

    /**
     * Toggles a schedule enabled state.
     */
    suspend fun toggleSchedule(id: Int, enabled: Boolean): Result<Schedule>

    /**
     * Pauses an active schedule for the specified [durationMinutes].
     */
    suspend fun pauseSchedule(id: Int, durationMinutes: Int): Result<Schedule>

    /**
     * Resumes a paused schedule immediately.
     */
    suspend fun resumeSchedule(id: Int): Result<Schedule>
}
