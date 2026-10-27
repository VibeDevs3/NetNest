package com.vibedevs3.netnest.domain.health.usecase

import com.vibedevs3.netnest.domain.health.model.FilteringState
import com.vibedevs3.netnest.domain.health.repository.HealthRepository
import javax.inject.Inject

/**
 * Restores filtering immediately and clears any pending pause on the box.
 */
class ResumeFilteringUseCase @Inject constructor(
    private val healthRepository: HealthRepository
) {
    suspend operator fun invoke(): Result<FilteringState> = healthRepository.resumeFiltering()
}
