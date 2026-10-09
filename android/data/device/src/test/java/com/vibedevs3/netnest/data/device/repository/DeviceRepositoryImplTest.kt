package com.vibedevs3.netnest.data.device.repository

import com.vibedevs3.netnest.core.database.DeviceDao
import com.vibedevs3.netnest.core.database.entity.DeviceEntity
import com.vibedevs3.netnest.data.device.remote.CreateDeviceRequest
import com.vibedevs3.netnest.data.device.remote.DeviceApi
import com.vibedevs3.netnest.data.device.remote.DeviceDto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

import com.vibedevs3.netnest.domain.device.model.Device

class DeviceRepositoryImplTest {

    private val fakeDao = object : DeviceDao {
        val inserted = mutableListOf<DeviceEntity>()
        override fun observeAll(): Flow<List<DeviceEntity>> = flowOf(inserted)
        override fun insertAll(devices: List<DeviceEntity>) {
            inserted.addAll(devices)
        }
    }

    private val fakeApi = object : DeviceApi {
        var createCalled = false
        var getCalled = false
        var nextCreateResponse = Response.success(Unit)
        var nextGetResponse = listOf(
            DeviceDto(
                id = 1,
                name = "Test Router",
                ipAddress = "192.168.1.1",
                networkIdentifier = "00:11:22:33:44:55",
                profileId = null,
                overridePolicyId = null,
                enabled = true,
                lastSeen = null,
                createdAt = "2024-01-01T00:00:00Z",
                updatedAt = "2024-01-01T00:00:00Z"
            )
        )

        override suspend fun getDevices(): List<DeviceDto> {
            getCalled = true
            return nextGetResponse
        }

        override suspend fun createDevice(request: CreateDeviceRequest): Response<Unit> {
            createCalled = true
            return nextCreateResponse
        }
    }

    @Test
    fun `addDevice successful POST triggers GET and updates Room`() = runTest {
        val repository = DeviceRepositoryImpl(fakeApi, fakeDao)
        
        // Initial state
        assertTrue(fakeDao.inserted.isEmpty())
        
        // Execute
        val newDevice = Device(
            id = 0,
            name = "Test Router",
            ipAddress = "",
            networkIdentifier = "00:11:22:33:44:55",
            profileId = null,
            overridePolicyId = null,
            enabled = true,
            lastSeen = null,
            createdAt = "",
            updatedAt = ""
        )
        val result = repository.addDevice(newDevice)
        
        // Verify success
        assertTrue(result.isSuccess)
        
        // Verify POST was called
        assertTrue(fakeApi.createCalled)
        
        // Verify GET was called
        assertTrue(fakeApi.getCalled)
        
        // Verify Room cache was updated via DAO
        assertEquals(1, fakeDao.inserted.size)
        assertEquals("Test Router", fakeDao.inserted[0].name)
        assertEquals("00:11:22:33:44:55", fakeDao.inserted[0].networkIdentifier)
    }
}
