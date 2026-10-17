package com.vibedevs3.netnest.domain.schedule.usecase

import com.vibedevs3.netnest.domain.schedule.model.Schedule
import com.vibedevs3.netnest.domain.schedule.repository.ScheduleRepository
import javax.inject.Inject

class UpdateScheduleUseCase @Inject constructor(
    private val scheduleRepository: ScheduleRepository
) {
    suspend operator fun invoke(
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
    ): Result<Schedule> {
        if (name != null && name.trim().isBlank()) {
            return Result.failure(IllegalArgumentException("Schedule name cannot be empty"))
        }
        if (days != null && days.trim().isBlank()) {
            return Result.failure(IllegalArgumentException("Schedule must select at least one active day"))
        }
        return scheduleRepository.updateSchedule(
            id = id,
            name = name?.trim(),
            policyId = policyId,
            days = days?.trim(),
            startTime = startTime?.trim(),
            endTime = endTime?.trim(),
            timezone = timezone?.trim(),
            enabled = enabled,
            targetProfileId = targetProfileId,
            targetDeviceId = targetDeviceId
        )
    }
}
