package com.vibedevs3.netnest.domain.health.usecase

import com.vibedevs3.netnest.domain.health.model.BoxHealth
import com.vibedevs3.netnest.domain.health.repository.HealthRepository
import javax.inject.Inject

/**
 * Use case to verify reachability and component health of a NetNest Box instance.
 */
class ProbeBoxHealthUseCase @Inject constructor(
    private val healthRepository: HealthRepository
) {
    suspend operator fun invoke(candidateBaseUrl: String): Result<BoxHealth> {
        return healthRepository.probeHealth(candidateBaseUrl)
    }
}
