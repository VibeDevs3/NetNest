package com.vibedevs3.netnest.domain.device.usecase

import com.vibedevs3.netnest.domain.device.repository.DeviceRepository
import javax.inject.Inject

class DeleteDeviceUseCase @Inject constructor(
    private val deviceRepository: DeviceRepository
) {
    suspend operator fun invoke(id: Int): Result<Unit> {
        return deviceRepository.deleteDevice(id)
    }
}
