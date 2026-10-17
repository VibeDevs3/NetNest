package com.vibedevs3.netnest.domain.health.usecase

import com.vibedevs3.netnest.domain.health.repository.HealthRepository
import javax.inject.Inject

class SetFilteringStatusUseCase @Inject constructor(
    private val healthRepository: HealthRepository
) {
    suspend operator fun invoke(enabled: Boolean): Result<Boolean> = healthRepository.setFilteringStatus(enabled)
}
