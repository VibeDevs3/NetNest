package com.vibedevs3.netnest.domain.health.usecase

import com.vibedevs3.netnest.domain.health.model.BoxSystemInfo
import com.vibedevs3.netnest.domain.health.repository.HealthRepository
import javax.inject.Inject

/**
 * Reads appliance identity and DNS diagnostics for the dashboard status strip.
 */
class GetSystemInfoUseCase @Inject constructor(
    private val healthRepository: HealthRepository
) {
    suspend operator fun invoke(): Result<BoxSystemInfo> = healthRepository.getSystemInfo()
}
