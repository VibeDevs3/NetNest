package com.vibedevs3.netnest.domain.schedule.usecase

import com.vibedevs3.netnest.domain.schedule.model.Schedule
import com.vibedevs3.netnest.domain.schedule.repository.ScheduleRepository
import javax.inject.Inject

class ResumeScheduleUseCase @Inject constructor(
    private val scheduleRepository: ScheduleRepository
) {
    suspend operator fun invoke(id: Int): Result<Schedule> =
        scheduleRepository.resumeSchedule(id)
}
