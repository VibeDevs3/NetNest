package com.vibedevs3.netnest.domain.schedule.usecase

import com.vibedevs3.netnest.domain.schedule.model.Schedule
import com.vibedevs3.netnest.domain.schedule.repository.ScheduleRepository
import javax.inject.Inject

class CreateScheduleUseCase @Inject constructor(
    private val scheduleRepository: ScheduleRepository
) {
    suspend operator fun invoke(
        name: String,
        policyId: Int,
        days: String,
        startTime: String,
        endTime: String,
        timezone: String = "UTC",
        enabled: Boolean = true,
        targetProfileId: Int? = null,
        targetDeviceId: Int? = null
    ): Result<Schedule> {
        val trimmedName = name.trim()
        if (trimmedName.isBlank()) {
            return Result.failure(IllegalArgumentException("Schedule name cannot be empty"))
        }
        val trimmedDays = days.trim()
        if (trimmedDays.isBlank()) {
            return Result.failure(IllegalArgumentException("Schedule must select at least one active day"))
        }
        return scheduleRepository.createSchedule(
            name = trimmedName,
            policyId = policyId,
            days = trimmedDays,
            startTime = startTime.trim(),
            endTime = endTime.trim(),
            timezone = timezone.trim().ifBlank { "UTC" },
            enabled = enabled,
            targetProfileId = targetProfileId,
            targetDeviceId = targetDeviceId
        )
    }
}
