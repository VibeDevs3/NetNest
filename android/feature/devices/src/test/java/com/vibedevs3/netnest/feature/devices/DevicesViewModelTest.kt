package com.vibedevs3.netnest.feature.devices

import app.cash.turbine.test
import com.vibedevs3.netnest.core.ui.text.UiText
import com.vibedevs3.netnest.domain.auth.repository.AppSettingsRepository
import com.vibedevs3.netnest.domain.device.model.Device
import com.vibedevs3.netnest.domain.device.repository.DeviceRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class DevicesViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private class FakeAppSettingsRepository : AppSettingsRepository {
        val storedUrl = MutableStateFlow<String?>(null)

        override val isOnboardingCompleted: Flow<Result<Boolean>>
            get() = MutableStateFlow(Result.success(true))

        override suspend fun setOnboardingCompleted(completed: Boolean): Result<Unit> = Result.success(Unit)

        override val boxBaseUrl: Flow<Result<String?>>
            get() = storedUrl.asStateFlow().map { Result.success(it) }

        override suspend fun getBoxBaseUrl(): Result<String?> = Result.success(storedUrl.value)

        override suspend fun setBoxBaseUrl(url: String): Result<Unit> {
            storedUrl.value = url
            return Result.success(Unit)
        }

        override suspend fun clearBoxBaseUrl(): Result<Unit> {
            storedUrl.value = null
            return Result.success(Unit)
        }
    }

    private class FakeDeviceRepository : DeviceRepository {
        val devicesFlow = MutableStateFlow<List<Device>>(emptyList())
        var syncResultToReturn: Result<Unit> = Result.success(Unit)
        var syncCallCount = 0

        override fun observeDevices(): Flow<List<Device>> = devicesFlow

        override suspend fun syncDevices(): Result<Unit> {
            syncCallCount++
            return syncResultToReturn
        }

        override suspend fun addDevice(device: Device): Result<Unit> = Result.success(Unit)
    }

    private lateinit var appSettingsRepository: FakeAppSettingsRepository
    private lateinit var deviceRepository: FakeDeviceRepository

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        appSettingsRepository = FakeAppSettingsRepository()
        deviceRepository = FakeDeviceRepository()
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(): DevicesViewModel {
        return DevicesViewModel(
            deviceRepository = deviceRepository,
            appSettingsRepository = appSettingsRepository
        )
    }

    @Test
    fun `initial state when box is not configured has isBoxConnected false`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isBoxConnected)
        assertTrue(state.devices.isEmpty())
        assertNull(state.errorMessage)
    }

    @Test
    fun `when box is configured and devices exist in Room, uiState maps devices correctly`() = runTest {
        appSettingsRepository.storedUrl.value = "http://192.168.0.171:8000/api/v1/"
        deviceRepository.devicesFlow.value = listOf(
            Device(
                id = 1,
                name = "Tanvir's Phone",
                ipAddress = "192.168.0.105",
                networkIdentifier = "AA:BB:CC:DD:EE:FF",
                profileId = 10,
                overridePolicyId = null,
                enabled = true,
                lastSeen = "2026-10-15T12:00:00Z",
                createdAt = "2026-10-15T00:00:00Z",
                updatedAt = "2026-10-15T12:00:00Z"
            )
        )

        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.isBoxConnected)
        assertEquals(1, state.devices.size)
        val deviceUi = state.devices.first()
        assertEquals("Tanvir's Phone", deviceUi.name)
        assertEquals("192.168.0.105", deviceUi.ipAddress)
        assertEquals("AA:BB:CC:DD:EE:FF", deviceUi.macAddress)
        assertTrue(deviceUi.isOnline)
        assertFalse(deviceUi.isBlocked)
        assertEquals("Profile #10", deviceUi.assignedProfileName)
    }

    @Test
    fun `refreshDevices triggers repository sync and clears error on success`() = runTest {
        appSettingsRepository.storedUrl.value = "http://192.168.0.171:8000/api/v1/"

        val viewModel = createViewModel()
        advanceUntilIdle()

        val initialSyncCalls = deviceRepository.syncCallCount

        viewModel.refreshDevices(isInitial = false)
        advanceUntilIdle()

        assertEquals(initialSyncCalls + 1, deviceRepository.syncCallCount)
        assertNull(viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `refreshDevices when sync fails sets sync error message`() = runTest {
        appSettingsRepository.storedUrl.value = "http://192.168.0.171:8000/api/v1/"
        val viewModel = createViewModel()
        advanceUntilIdle()

        deviceRepository.syncResultToReturn = Result.failure(IOException("Server error"))

        viewModel.refreshDevices(isInitial = false)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNotNull(state.errorMessage)
        val error = state.errorMessage as UiText.StringResource
        assertEquals(R.string.devices_error_sync_failed, error.resId)
    }

    @Test
    fun `onConnectBoxClicked emits NavigateToConnectBox event`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.events.test {
            viewModel.onConnectBoxClicked()
            advanceUntilIdle()

            val event = awaitItem()
            assertTrue(event is DevicesEvent.NavigateToConnectBox)
        }
    }
}
