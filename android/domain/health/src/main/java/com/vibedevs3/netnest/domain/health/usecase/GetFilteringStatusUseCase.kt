package com.vibedevs3.netnest.domain.health.usecase

import com.vibedevs3.netnest.domain.health.repository.HealthRepository
import javax.inject.Inject

class GetFilteringStatusUseCase @Inject constructor(
    private val healthRepository: HealthRepository
) {
    suspend operator fun invoke(): Result<Boolean> = healthRepository.getFilteringStatus()
}
