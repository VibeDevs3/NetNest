package com.vibedevs3.netnest.domain.health.usecase

import com.vibedevs3.netnest.domain.health.model.AvailableWifiNetwork
import com.vibedevs3.netnest.domain.health.repository.HealthRepository
import javax.inject.Inject

/**
 * Scans for available 2.4 GHz Wi-Fi networks broadcast near the NetNest Lite appliance.
 */
class ScanWifiUseCase @Inject constructor(
    private val healthRepository: HealthRepository
) {
    suspend operator fun invoke(): Result<List<AvailableWifiNetwork>> =
        healthRepository.scanWifi()
}
