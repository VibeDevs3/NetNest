package com.vibedevs3.netnest.domain.device.usecase

import com.vibedevs3.netnest.domain.device.repository.DeviceRepository
import javax.inject.Inject

class SyncDevicesUseCase @Inject constructor(
    private val deviceRepository: DeviceRepository
) {
    suspend operator fun invoke(forceDiscovery: Boolean = false): Result<Unit> {
        return if (forceDiscovery) {
            deviceRepository.discoverDevices()
        } else {
            deviceRepository.syncDevices()
        }
    }
}
