package com.vibedevs3.netnest.domain.health.usecase

import com.vibedevs3.netnest.domain.health.repository.HealthRepository
import javax.inject.Inject

/**
 * Executes an authoritative factory reset on the connected NetNest Box appliance.
 *
 * This wipes all local child profiles, devices, rules, bedtime schedules,
 * activity logs, and the local admin passcode, restoring AdGuard Home rules
 * to clean defaults and reverting the appliance to an uninitialized state.
 */
class FactoryResetBoxUseCase @Inject constructor(
    private val healthRepository: HealthRepository
) {
    suspend operator fun invoke(): Result<Unit> {
        return healthRepository.factoryReset()
    }
}
