package com.vibedevs3.netnest.domain.device.usecase

import app.cash.turbine.test
import com.vibedevs3.netnest.domain.device.model.Device
import com.vibedevs3.netnest.domain.device.repository.DeviceRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class DeviceUseCasesTest {

    private val repository: DeviceRepository = mockk()
    private lateinit var observeDevicesUseCase: ObserveDevicesUseCase
    private lateinit var syncDevicesUseCase: SyncDevicesUseCase
    private lateinit var updateDeviceUseCase: UpdateDeviceUseCase
    private lateinit var deleteDeviceUseCase: DeleteDeviceUseCase

    private val sampleDevice = Device(
        id = 1,
        name = "Pixel 9",
        ipAddress = "192.168.0.50",
        networkIdentifier = "AA:BB:CC:11:22:33",
        profileId = 2,
        overridePolicyId = null,
        enabled = true,
        lastSeen = "2026-10-16T10:00:00Z",
        createdAt = "2026-10-16T08:00:00Z",
        updatedAt = "2026-10-16T10:00:00Z"
    )

    @BeforeEach
    fun setUp() {
        observeDevicesUseCase = ObserveDevicesUseCase(repository)
        syncDevicesUseCase = SyncDevicesUseCase(repository)
        updateDeviceUseCase = UpdateDeviceUseCase(repository)
        deleteDeviceUseCase = DeleteDeviceUseCase(repository)
    }

    @Test
    fun `ObserveDevicesUseCase delegates to repository observeDevices`() = runTest {
        every { repository.observeDevices() } returns flowOf(listOf(sampleDevice))

        observeDevicesUseCase().test {
            val list = awaitItem()
            assertEquals(1, list.size)
            assertEquals("Pixel 9", list[0].name)
            awaitComplete()
        }
    }

    @Test
    fun `SyncDevicesUseCase calls repository syncDevices and returns result`() = runTest {
        coEvery { repository.syncDevices() } returns Result.success(Unit)

        val result = syncDevicesUseCase()
        assertTrue(result.isSuccess)
        coVerify(exactly = 1) { repository.syncDevices() }
    }

    @Test
    fun `UpdateDeviceUseCase calls repository updateDevice with all parameters`() = runTest {
        val updated = sampleDevice.copy(name = "Living Room TV", enabled = false)
        coEvery {
            repository.updateDevice(
                id = 1,
                name = "Living Room TV",
                profileId = 3,
                overridePolicyId = 5,
                enabled = false
            )
        } returns Result.success(updated)

        val result = updateDeviceUseCase(
            id = 1,
            name = "Living Room TV",
            profileId = 3,
            overridePolicyId = 5,
            enabled = false
        )

        assertTrue(result.isSuccess)
        assertEquals("Living Room TV", result.getOrNull()?.name)
        assertEquals(false, result.getOrNull()?.enabled)
        coVerify(exactly = 1) {
            repository.updateDevice(
                id = 1,
                name = "Living Room TV",
                profileId = 3,
                overridePolicyId = 5,
                enabled = false
            )
        }
    }

    @Test
    fun `DeleteDeviceUseCase calls repository deleteDevice`() = runTest {
        coEvery { repository.deleteDevice(1) } returns Result.success(Unit)

        val result = deleteDeviceUseCase(1)
        assertTrue(result.isSuccess)
        coVerify(exactly = 1) { repository.deleteDevice(1) }
    }
}
