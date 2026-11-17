package com.vibedevs3.netnest.domain.health.usecase

import com.vibedevs3.netnest.domain.health.repository.HealthRepository
import javax.inject.Inject

/**
 * Provisions target Wi-Fi network credentials to NetNest Lite to join home network.
 */
class ConfigureWifiUseCase @Inject constructor(
    private val healthRepository: HealthRepository
) {
    suspend operator fun invoke(ssid: String, password: String): Result<Unit> =
        healthRepository.configureWifi(ssid, password)
}
