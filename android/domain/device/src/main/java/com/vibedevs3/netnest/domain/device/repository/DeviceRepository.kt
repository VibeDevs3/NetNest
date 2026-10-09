package com.vibedevs3.netnest.domain.device.repository

import com.vibedevs3.netnest.domain.device.model.Device
import kotlinx.coroutines.flow.Flow

interface DeviceRepository {
    fun observeDevices(): Flow<List<Device>>
    suspend fun syncDevices(): Result<Unit>
    suspend fun addDevice(device: Device): Result<Unit>
}
