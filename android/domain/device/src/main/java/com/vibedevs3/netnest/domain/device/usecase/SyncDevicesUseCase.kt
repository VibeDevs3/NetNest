package com.vibedevs3.netnest.domain.device.usecase

import com.vibedevs3.netnest.domain.device.repository.DeviceRepository
import javax.inject.Inject

class SyncDevicesUseCase @Inject constructor(
    private val deviceRepository: DeviceRepository
) {
    suspend operator fun invoke(): Result<Unit> {
        return deviceRepository.syncDevices()
    }
}
