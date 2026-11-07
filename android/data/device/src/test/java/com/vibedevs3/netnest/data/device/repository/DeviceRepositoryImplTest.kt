package com.vibedevs3.netnest.data.device.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.vibedevs3.netnest.core.database.DeviceDao
import com.vibedevs3.netnest.core.database.NetNestDatabase
import com.vibedevs3.netnest.core.database.entity.DeviceEntity
import com.vibedevs3.netnest.data.device.remote.CreateDeviceRequest
import com.vibedevs3.netnest.data.device.remote.DeviceApi
import com.vibedevs3.netnest.data.device.remote.DeviceDto
import com.vibedevs3.netnest.domain.device.model.Device
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import retrofit2.Response
import okhttp3.ResponseBody.Companion.toResponseBody

@RunWith(AndroidJUnit4::class)
class DeviceRepositoryImplTest {

    private lateinit var database: NetNestDatabase
    private lateinit var dao: DeviceDao

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(
            context,
            NetNestDatabase::class.java
        ).allowMainThreadQueries().build()
        dao = database.deviceDao()
    }

    @After
    fun teardown() {
        database.close()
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

        var discoverCalled = false
        override suspend fun discoverDevices(): List<DeviceDto> {
            discoverCalled = true
            return nextGetResponse
        }

        override suspend fun deleteDevice(deviceId: Int): Response<Unit> { return Response.success(Unit) }

        override suspend fun createDevice(request: CreateDeviceRequest): Response<Unit> {
            createCalled = true
            return nextCreateResponse
        }

        var updateCalled = false
        var lastUpdateRequest: com.vibedevs3.netnest.data.device.remote.DeviceUpdateRequest? = null
        override suspend fun updateDevice(
            deviceId: Int,
            request: com.vibedevs3.netnest.data.device.remote.DeviceUpdateRequest
        ): DeviceDto {
            updateCalled = true
            lastUpdateRequest = request
            return DeviceDto(
                id = deviceId,
                name = request.name ?: "Updated Device",
                ipAddress = "192.168.1.1",
                networkIdentifier = "00:11:22:33:44:55",
                profileId = request.profileId,
                overridePolicyId = request.overridePolicyId,
                enabled = request.enabled ?: true,
                lastSeen = null,
                createdAt = "2024-01-01T00:00:00Z",
                updatedAt = "2024-01-01T00:00:00Z"
            )
        }
    }

    @Test
    fun `addDevice successful POST triggers GET and updates Room`() = runTest {
        val repository = DeviceRepositoryImpl(fakeApi, dao)
        
        // Initial state
        val initialCache = repository.observeDevices().first()
        assertTrue(initialCache.isEmpty())
        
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
        val updatedCache = repository.observeDevices().first()
        assertEquals(1, updatedCache.size)
        assertEquals("Test Router", updatedCache[0].name)
        assertEquals("00:11:22:33:44:55", updatedCache[0].networkIdentifier)
    }

    @Test
    fun `addDevice failed POST does not trigger GET or update Room`() = runTest {
        val repository = DeviceRepositoryImpl(fakeApi, dao)
        
        // Setup failed POST
        fakeApi.nextCreateResponse = Response.error(400, "Error".toResponseBody(null))
        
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
        
        // Verify failure
        assertTrue(result.isFailure)
        
        // Verify POST was called
        assertTrue(fakeApi.createCalled)
        
        // Verify GET was NOT called
        assertTrue(!fakeApi.getCalled)
        
        // Verify Room cache was NOT updated
        val updatedCache = repository.observeDevices().first()
        assertTrue(updatedCache.isEmpty())
    }

    @Test
    fun `syncDevices successful GET inserts devices into Room and emits via observeDevices`() = runTest {
        val repository = DeviceRepositoryImpl(fakeApi, dao)

        fakeApi.nextGetResponse = listOf(
            DeviceDto(
                id = 42,
                name = "Living Room TV",
                ipAddress = "192.168.0.120",
                networkIdentifier = "11:22:33:44:55:66",
                profileId = 3,
                overridePolicyId = null,
                enabled = true,
                lastSeen = "2026-10-15T12:00:00Z",
                isOnline = true,
                presenceUpdatedAt = "2026-10-15T12:00:00Z",
                createdAt = "2026-10-15T00:00:00Z",
                updatedAt = "2026-10-15T12:00:00Z"
            )
        )

        val result = repository.syncDevices()
        assertTrue(result.isSuccess)
        assertTrue(fakeApi.getCalled)

        val persisted = repository.observeDevices().first()
        assertEquals(1, persisted.size)
        assertEquals("Living Room TV", persisted[0].name)
        assertEquals("192.168.0.120", persisted[0].ipAddress)
        assertEquals("11:22:33:44:55:66", persisted[0].networkIdentifier)
        assertEquals(3, persisted[0].profileId)
        assertTrue(persisted[0].isOnline)
        assertEquals("2026-10-15T12:00:00Z", persisted[0].presenceUpdatedAt)
    }

    @Test
    fun `syncDevices failed GET returns failure without crashing or wiping Room cache`() = runTest {
        val repository = DeviceRepositoryImpl(fakeApi, dao)

        // Seed Room with 1 device
        fakeApi.nextGetResponse = listOf(
            DeviceDto(
                id = 1,
                name = "Existing Device",
                ipAddress = "192.168.0.50",
                networkIdentifier = "AA:BB:CC:DD:EE:01",
                profileId = null,
                overridePolicyId = null,
                enabled = true,
                lastSeen = null,
                createdAt = "2026-10-15T00:00:00Z",
                updatedAt = "2026-10-15T00:00:00Z"
            )
        )
        repository.syncDevices()
        assertEquals(1, repository.observeDevices().first().size)

        // Now make API throw 401 unauthorized / IOException
        val failingApi = object : DeviceApi {
            override suspend fun getDevices(): List<DeviceDto> {
                throw retrofit2.HttpException(
                    Response.error<Unit>(401, "Unauthorized".toResponseBody(null))
                )
            }
            override suspend fun discoverDevices(): List<DeviceDto> {
                throw retrofit2.HttpException(
                    Response.error<Unit>(401, "Unauthorized".toResponseBody(null))
                )
            }
            override suspend fun createDevice(request: CreateDeviceRequest): Response<Unit> = Response.success(Unit)

            override suspend fun deleteDevice(deviceId: Int): Response<Unit> = Response.success(Unit)
            override suspend fun updateDevice(
                deviceId: Int,
                request: com.vibedevs3.netnest.data.device.remote.DeviceUpdateRequest
            ): DeviceDto {
                throw retrofit2.HttpException(
                    Response.error<Unit>(500, "Server Error".toResponseBody(null))
                )
            }
        }
        val failingRepo = DeviceRepositoryImpl(failingApi, dao)

        val result = failingRepo.syncDevices()
        assertTrue(result.isFailure)

        // Existing Room cache is preserved intact
        val remaining = failingRepo.observeDevices().first()
        assertEquals(1, remaining.size)
        assertEquals("Existing Device", remaining[0].name)
    }

    @Test
    fun `updateDevice successful PUT updates Room cache and returns domain Device`() = runTest {
        val repository = DeviceRepositoryImpl(fakeApi, dao)

        // Seed Room with 1 device
        repository.syncDevices()
        val initialDevice = repository.observeDevices().first().first()
        assertEquals("Test Router", initialDevice.name)

        // Update device name and disable
        val result = repository.updateDevice(
            id = initialDevice.id,
            name = "Office Gateway",
            enabled = false
        )

        assertTrue(result.isSuccess)
        val updated = result.getOrNull()
        assertEquals("Office Gateway", updated?.name)
        assertEquals(false, updated?.enabled)

        // Verify Room cache reflects update
        val cached = repository.observeDevices().first().first()
        assertEquals("Office Gateway", cached.name)
        assertEquals(false, cached.enabled)
    }

    @Test
    fun `deleteDevice successful DELETE removes device from Room cache`() = runTest {
        val repository = DeviceRepositoryImpl(fakeApi, dao)

        // Seed Room with 1 device
        repository.syncDevices()
        assertEquals(1, repository.observeDevices().first().size)

        // Delete device
        val result = repository.deleteDevice(1)
        assertTrue(result.isSuccess)

        // Verify Room cache is now empty
        val cached = repository.observeDevices().first()
        assertTrue(cached.isEmpty())
    }

    @Test
    fun `discoverDevices triggers POST and populates Room with discovered devices`() = runTest {
        val repository = DeviceRepositoryImpl(fakeApi, dao)

        val result = repository.discoverDevices()
        assertTrue(result.isSuccess)
        assertTrue(fakeApi.discoverCalled)

        val cached = repository.observeDevices().first()
        assertEquals(1, cached.size)
        assertEquals("Test Router", cached.first().name)
    }

    @Test
    fun `discoverDevices within debounce window falls back to lightweight syncDevices`() = runTest {
        val repository = DeviceRepositoryImpl(fakeApi, dao)

        // First call triggers full discovery
        val result1 = repository.discoverDevices()
        assertTrue(result1.isSuccess)
        assertTrue(fakeApi.discoverCalled)
        assertEquals(1, repository.observeDevices().first().size)

        // Reset flags
        fakeApi.discoverCalled = false
        fakeApi.getCalled = false

        // Immediate second call should be debounced and fall back to getDevices (syncDevices)
        val result2 = repository.discoverDevices()
        assertTrue(result2.isSuccess)
        org.junit.Assert.assertFalse(fakeApi.discoverCalled)
        assertTrue(fakeApi.getCalled)
    }

    @Test
    fun `syncDevices prunes stale local devices that no longer exist on server`() = runTest {
        val repository = DeviceRepositoryImpl(fakeApi, dao)

        // Seed stale device in Room
        dao.insert(
            DeviceEntity(
                id = 99,
                name = "Stale Placeholder",
                ipAddress = null,
                networkIdentifier = "00:99:99:99:99:99",
                profileId = null,
                overridePolicyId = null,
                enabled = true,
                lastSeen = null,
                createdAt = "2024-01-01T00:00:00Z",
                updatedAt = "2024-01-01T00:00:00Z"
            )
        )
        val initialCached = repository.observeDevices().first()
        assertEquals(1, initialCached.size)
        assertEquals(99, initialCached.first().id)

        // Sync with server (which only returns id=1)
        val result = repository.syncDevices()
        assertTrue(result.isSuccess)

        // Stale device 99 must be pruned, leaving only server device 1
        val updatedCached = repository.observeDevices().first()
        assertEquals(1, updatedCached.size)
        assertEquals(1, updatedCached.first().id)
        assertEquals("Test Router", updatedCached.first().name)
    }
}


