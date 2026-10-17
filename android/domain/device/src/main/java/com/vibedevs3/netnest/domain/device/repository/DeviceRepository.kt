package com.vibedevs3.netnest.domain.device.repository

import com.vibedevs3.netnest.domain.device.model.Device
import kotlinx.coroutines.flow.Flow

interface DeviceRepository {
    fun observeDevices(): Flow<List<Device>>
    suspend fun syncDevices(): Result<Unit>
    suspend fun discoverDevices(): Result<Unit> = syncDevices()
    suspend fun addDevice(device: Device): Result<Unit>

    suspend fun updateDevice(
        id: Int,
        name: String? = null,
        customName: String? = null,
        profileId: Int? = null,
        overridePolicyId: Int? = null,
        enabled: Boolean? = null
    ): Result<Device>
    suspend fun deleteDevice(id: Int): Result<Unit>
}
