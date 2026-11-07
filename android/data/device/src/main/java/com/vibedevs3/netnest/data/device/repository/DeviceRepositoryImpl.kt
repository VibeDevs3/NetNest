package com.vibedevs3.netnest.data.device.repository

import com.vibedevs3.netnest.core.database.DeviceDao
import com.vibedevs3.netnest.core.database.entity.DeviceEntity
import com.vibedevs3.netnest.data.device.remote.DeviceApi
import com.vibedevs3.netnest.data.device.remote.DeviceDto
import com.vibedevs3.netnest.data.device.remote.CreateDeviceRequest
import com.vibedevs3.netnest.data.device.remote.DeviceUpdateRequest
import com.vibedevs3.netnest.domain.device.model.Device
import com.vibedevs3.netnest.domain.device.repository.DeviceRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DeviceRepositoryImpl @Inject constructor(
    private val deviceApi: DeviceApi,
    private val deviceDao: DeviceDao
) : DeviceRepository {

    @Volatile
    internal var lastDiscoveryTimestampMs: Long = 0L

    companion object {
        const val DISCOVERY_DEBOUNCE_MS: Long = 10_000L
    }

    override fun observeDevices(): Flow<List<Device>> {
        return deviceDao.observeAll().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun syncDevices(): Result<Unit> = withContext(Dispatchers.IO) {
        return@withContext try {
            val dtos = deviceApi.getDevices()
            val entities = dtos.map { it.toEntity() }
            if (entities.isNotEmpty()) {
                deviceDao.deleteNotIn(entities.map { it.id })
                deviceDao.insertAll(entities)
            } else {
                deviceDao.clearAll()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun discoverDevices(): Result<Unit> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        if (lastDiscoveryTimestampMs > 0 && (now - lastDiscoveryTimestampMs) < DISCOVERY_DEBOUNCE_MS) {
            // Rapid discovery: fall back to lightweight sync to prevent ARP sweep storms on appliance
            return@withContext syncDevices()
        }
        return@withContext try {
            val dtos = deviceApi.discoverDevices()
            val entities = dtos.map { it.toEntity() }
            if (entities.isNotEmpty()) {
                deviceDao.deleteNotIn(entities.map { it.id })
                deviceDao.insertAll(entities)
            } else {
                deviceDao.clearAll()
            }
            lastDiscoveryTimestampMs = System.currentTimeMillis()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }


    override suspend fun addDevice(device: Device): Result<Unit> = withContext(Dispatchers.IO) {
        return@withContext try {
            val response = deviceApi.createDevice(
                CreateDeviceRequest(name = device.name, networkIdentifier = device.networkIdentifier)
            )
            if (response.isSuccessful) {
                // Fulfill the requirement: subsequent GET to hydrate Room
                syncDevices()
            } else {
                Result.failure(Exception("Failed to add device: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateDevice(
        id: Int,
        name: String?,
        customName: String?,
        profileId: Int?,
        overridePolicyId: Int?,
        enabled: Boolean?
    ): Result<Device> = withContext(Dispatchers.IO) {
        return@withContext try {
            val updatedDto = deviceApi.updateDevice(
                deviceId = id,
                request = DeviceUpdateRequest(
                    name = name,
                    customName = customName,
                    profileId = profileId,
                    overridePolicyId = overridePolicyId,
                    enabled = enabled
                )
            )
            deviceDao.update(updatedDto.toEntity())
            Result.success(updatedDto.toDomain())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteDevice(id: Int): Result<Unit> = withContext(Dispatchers.IO) {
        return@withContext try {
            val response = deviceApi.deleteDevice(id)
            if (response.isSuccessful) {
                deviceDao.deleteById(id)
                Result.success(Unit)
            } else {
                Result.failure(Exception("Failed to delete device: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

// Mappers

fun DeviceEntity.toDomain(): Device {
    return Device(
        id = id,
        name = name,
        customName = customName,
        brand = brand,
        model = model,
        deviceCategory = deviceCategory,
        confidenceScore = confidenceScore,
        ipAddress = ipAddress,
        networkIdentifier = networkIdentifier,
        profileId = profileId,
        overridePolicyId = overridePolicyId,
        enabled = enabled,
        lastSeen = lastSeen,
        isOnline = isOnline,
        presenceUpdatedAt = presenceUpdatedAt,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

fun DeviceDto.toEntity(): DeviceEntity {
    return DeviceEntity(
        id = id,
        name = name,
        customName = customName,
        brand = brand,
        model = model,
        deviceCategory = deviceCategory,
        confidenceScore = confidenceScore,
        ipAddress = ipAddress,
        networkIdentifier = networkIdentifier,
        profileId = profileId,
        overridePolicyId = overridePolicyId,
        enabled = enabled,
        lastSeen = lastSeen,
        isOnline = isOnline,
        presenceUpdatedAt = presenceUpdatedAt,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

fun DeviceDto.toDomain(): Device = toEntity().toDomain()
