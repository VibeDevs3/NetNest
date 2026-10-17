package com.vibedevs3.netnest.domain.device.usecase

import com.vibedevs3.netnest.domain.device.model.Device
import com.vibedevs3.netnest.domain.device.repository.DeviceRepository
import javax.inject.Inject

class UpdateDeviceUseCase @Inject constructor(
    private val deviceRepository: DeviceRepository
) {
    suspend operator fun invoke(
        id: Int,
        name: String? = null,
        customName: String? = null,
        profileId: Int? = null,
        overridePolicyId: Int? = null,
        enabled: Boolean? = null
    ): Result<Device> {
        return deviceRepository.updateDevice(
            id = id,
            name = name,
            customName = customName,
            profileId = profileId,
            overridePolicyId = overridePolicyId,
            enabled = enabled
        )
    }
}
