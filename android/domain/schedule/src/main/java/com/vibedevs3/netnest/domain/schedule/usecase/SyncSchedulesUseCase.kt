package com.vibedevs3.netnest.domain.schedule.usecase

import com.vibedevs3.netnest.domain.schedule.repository.ScheduleRepository
import javax.inject.Inject

class SyncSchedulesUseCase @Inject constructor(
    private val scheduleRepository: ScheduleRepository
) {
    suspend operator fun invoke(): Result<Unit> = scheduleRepository.syncSchedules()
}
