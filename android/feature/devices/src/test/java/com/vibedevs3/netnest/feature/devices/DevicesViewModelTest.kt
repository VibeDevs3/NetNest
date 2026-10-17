package com.vibedevs3.netnest.feature.devices

import app.cash.turbine.test
import com.vibedevs3.netnest.core.ui.text.UiText
import com.vibedevs3.netnest.domain.auth.repository.AppSettingsRepository
import com.vibedevs3.netnest.domain.device.model.Device
import com.vibedevs3.netnest.domain.device.repository.DeviceRepository
import com.vibedevs3.netnest.domain.device.usecase.DeleteDeviceUseCase
import com.vibedevs3.netnest.domain.device.usecase.ObserveDevicesUseCase
import com.vibedevs3.netnest.domain.device.usecase.SyncDevicesUseCase
import com.vibedevs3.netnest.domain.device.usecase.UpdateDeviceUseCase
import com.vibedevs3.netnest.domain.profile.model.Profile
import com.vibedevs3.netnest.domain.profile.repository.ProfileRepository
import com.vibedevs3.netnest.domain.profile.usecase.ObserveProfilesUseCase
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
        var updateResultToReturn: Result<Device>? = null
        var deleteResultToReturn: Result<Unit> = Result.success(Unit)
        var syncCallCount = 0
        var lastUpdatedId: Int? = null
        var lastUpdatedName: String? = null
        var lastUpdatedProfileId: Int? = null
        var lastUpdatedEnabled: Boolean? = null
        var lastDeletedId: Int? = null

        override fun observeDevices(): Flow<List<Device>> = devicesFlow

        override suspend fun syncDevices(): Result<Unit> {
            syncCallCount++
            return syncResultToReturn
        }

        override suspend fun addDevice(device: Device): Result<Unit> = Result.success(Unit)

        override suspend fun updateDevice(
            id: Int,
            name: String?,
            profileId: Int?,
            overridePolicyId: Int?,
            enabled: Boolean?
        ): Result<Device> {
            lastUpdatedId = id
            lastUpdatedName = name
            lastUpdatedProfileId = profileId
            lastUpdatedEnabled = enabled
            return updateResultToReturn ?: Result.success(
                Device(
                    id = id,
                    name = name ?: "Updated Device",
                    ipAddress = "192.168.0.100",
                    networkIdentifier = "AA:BB:CC:DD:EE:FF",
                    profileId = profileId,
                    overridePolicyId = overridePolicyId,
                    enabled = enabled ?: true,
                    lastSeen = "2026-10-16T12:00:00Z",
                    createdAt = "2026-10-16T00:00:00Z",
                    updatedAt = "2026-10-16T12:00:00Z"
                )
            )
        }

        override suspend fun deleteDevice(id: Int): Result<Unit> {
            lastDeletedId = id
            return deleteResultToReturn
        }
    }

    private class FakeProfileRepository : ProfileRepository {
        val profilesFlow = MutableStateFlow<List<Profile>>(emptyList())

        override fun observeProfiles(): Flow<List<Profile>> = profilesFlow

        override fun observeProfile(id: Int): Flow<Profile?> = profilesFlow.map { it.find { p -> p.id == id } }

        override suspend fun syncProfiles(): Result<Unit> = Result.success(Unit)

        override suspend fun createProfile(name: String, description: String?, enabled: Boolean, policyId: Int?): Result<Profile> =
            Result.success(Profile(1, name, description, enabled, policyId, "", ""))

        override suspend fun updateProfile(id: Int, name: String?, description: String?, enabled: Boolean?, policyId: Int?): Result<Profile> =
            Result.success(Profile(id, name ?: "", description, enabled ?: true, policyId, "", ""))

        override suspend fun deleteProfile(id: Int): Result<Unit> = Result.success(Unit)
    }

    private lateinit var appSettingsRepository: FakeAppSettingsRepository
    private lateinit var deviceRepository: FakeDeviceRepository
    private lateinit var profileRepository: FakeProfileRepository

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        appSettingsRepository = FakeAppSettingsRepository()
        deviceRepository = FakeDeviceRepository()
        profileRepository = FakeProfileRepository()
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(): DevicesViewModel {
        return DevicesViewModel(
            observeDevicesUseCase = ObserveDevicesUseCase(deviceRepository),
            observeProfilesUseCase = ObserveProfilesUseCase(profileRepository),
            syncDevicesUseCase = SyncDevicesUseCase(deviceRepository),
            updateDeviceUseCase = UpdateDeviceUseCase(deviceRepository),
            deleteDeviceUseCase = DeleteDeviceUseCase(deviceRepository),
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
    fun `when box is configured and devices exist in Room, uiState maps devices and profiles correctly`() = runTest {
        appSettingsRepository.storedUrl.value = "http://192.168.0.171:8000/api/v1/"
        profileRepository.profilesFlow.value = listOf(
            Profile(
                id = 10,
                name = "Tanvir",
                description = "Kids Profile",
                enabled = true,
                policyId = null,
                createdAt = "2026-10-15T00:00:00Z",
                updatedAt = "2026-10-15T00:00:00Z"
            )
        )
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
        assertEquals(1, state.profiles.size)
        assertEquals("Tanvir", state.profiles.first().name)

        val deviceUi = state.devices.first()
        assertEquals("Tanvir's Phone", deviceUi.name)
        assertEquals("192.168.0.105", deviceUi.ipAddress)
        assertEquals("AA:BB:CC:DD:EE:FF", deviceUi.macAddress)
        assertTrue(deviceUi.isOnline)
        assertTrue(deviceUi.isProtected)
        assertFalse(deviceUi.isBlocked)
        assertEquals(10, deviceUi.assignedProfileId)
        assertEquals("Tanvir", deviceUi.assignedProfileName)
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

    @Test
    fun `onRenameClicked and onRenameInputChanged manage rename state properly`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        val deviceUi = DeviceUiModel(
            id = 42,
            name = "Old Router Name",
            ipAddress = "192.168.0.1",
            macAddress = "00:11:22:33:44:55",
            isOnline = true,
            isProtected = true,
            isBlocked = false
        )

        viewModel.onRenameClicked(deviceUi)
        assertEquals(deviceUi, viewModel.uiState.value.selectedDeviceForRename)
        assertEquals("Old Router Name", viewModel.uiState.value.renameInput)

        viewModel.onRenameInputChanged("New Router Name")
        assertEquals("New Router Name", viewModel.uiState.value.renameInput)

        viewModel.onDismissRename()
        assertNull(viewModel.uiState.value.selectedDeviceForRename)
        assertEquals("", viewModel.uiState.value.renameInput)
    }

    @Test
    fun `onConfirmRename successfully calls updateDevice and emits success event`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        val deviceUi = DeviceUiModel(
            id = 42,
            name = "Old Router Name",
            ipAddress = "192.168.0.1",
            macAddress = "00:11:22:33:44:55",
            isOnline = true,
            isProtected = true,
            isBlocked = false
        )

        viewModel.onRenameClicked(deviceUi)
        viewModel.onRenameInputChanged("New Router Name")

        viewModel.events.test {
            viewModel.onConfirmRename()
            advanceUntilIdle()

            assertEquals(42, deviceRepository.lastUpdatedId)
            assertEquals("New Router Name", deviceRepository.lastUpdatedName)
            assertNull(viewModel.uiState.value.selectedDeviceForRename)

            val event = awaitItem()
            assertTrue(event is DevicesEvent.ShowMessage)
            val msg = (event as DevicesEvent.ShowMessage).message as UiText.StringResource
            assertEquals(R.string.devices_success_renamed, msg.resId)
        }
    }

    @Test
    fun `onConfirmRename when repository fails emits error event`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        deviceRepository.updateResultToReturn = Result.failure(IOException("Network error"))

        val deviceUi = DeviceUiModel(
            id = 42,
            name = "Old Name",
            ipAddress = "192.168.0.1",
            macAddress = "00:11:22:33:44:55",
            isOnline = true,
            isProtected = true,
            isBlocked = false
        )

        viewModel.onRenameClicked(deviceUi)
        viewModel.onRenameInputChanged("New Name")

        viewModel.events.test {
            viewModel.onConfirmRename()
            advanceUntilIdle()

            val event = awaitItem()
            assertTrue(event is DevicesEvent.ShowMessage)
            val msg = (event as DevicesEvent.ShowMessage).message as UiText.StringResource
            assertEquals(R.string.devices_error_update_failed, msg.resId)
        }
    }

    @Test
    fun `onAssignProfileClicked, onDismissAssignProfile and onConfirmAssignProfile manage profile assignment flow`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        val deviceUi = DeviceUiModel(
            id = 42,
            name = "iPad",
            ipAddress = "192.168.0.88",
            macAddress = "00:11:22:33:44:55",
            isOnline = true,
            isProtected = true,
            isBlocked = false
        )

        viewModel.onAssignProfileClicked(deviceUi)
        assertEquals(deviceUi, viewModel.uiState.value.selectedDeviceForProfileAssignment)

        viewModel.onDismissAssignProfile()
        assertNull(viewModel.uiState.value.selectedDeviceForProfileAssignment)

        viewModel.onAssignProfileClicked(deviceUi)
        viewModel.events.test {
            viewModel.onConfirmAssignProfile(profileId = 15)
            advanceUntilIdle()

            assertEquals(42, deviceRepository.lastUpdatedId)
            assertEquals(15, deviceRepository.lastUpdatedProfileId)
            assertNull(viewModel.uiState.value.selectedDeviceForProfileAssignment)

            val event = awaitItem()
            assertTrue(event is DevicesEvent.ShowMessage)
            val msg = (event as DevicesEvent.ShowMessage).message as UiText.StringResource
            assertEquals(R.string.devices_success_profile_assigned, msg.resId)
        }
    }

    @Test
    fun `onConfirmAssignProfile with null profileId unassigns device from profile`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        val deviceUi = DeviceUiModel(
            id = 42,
            name = "iPad",
            ipAddress = "192.168.0.88",
            macAddress = "00:11:22:33:44:55",
            isOnline = true,
            isProtected = true,
            isBlocked = false,
            assignedProfileId = 15,
            assignedProfileName = "Amina"
        )

        viewModel.onAssignProfileClicked(deviceUi)
        viewModel.events.test {
            viewModel.onConfirmAssignProfile(profileId = null)
            advanceUntilIdle()

            assertEquals(42, deviceRepository.lastUpdatedId)
            assertNull(deviceRepository.lastUpdatedProfileId)
            assertNull(viewModel.uiState.value.selectedDeviceForProfileAssignment)

            val event = awaitItem()
            assertTrue(event is DevicesEvent.ShowMessage)
            val msg = (event as DevicesEvent.ShowMessage).message as UiText.StringResource
            assertEquals(R.string.devices_success_profile_assigned, msg.resId)
        }
    }

    @Test
    fun `onToggleProtection calls updateDevice with updated enabled value`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        val deviceUi = DeviceUiModel(
            id = 55,
            name = "Work Laptop",
            ipAddress = "192.168.0.40",
            macAddress = "11:22:33:44:55:66",
            isOnline = true,
            isProtected = true,
            isBlocked = false
        )

        viewModel.onToggleProtection(deviceUi, isProtected = false)
        advanceUntilIdle()

        assertEquals(55, deviceRepository.lastUpdatedId)
        assertEquals(false, deviceRepository.lastUpdatedEnabled)
    }

    @Test
    fun `onDeleteClicked, dismiss, and onConfirmDelete manage delete flow properly`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        val deviceUi = DeviceUiModel(
            id = 99,
            name = "Guest Device",
            ipAddress = "192.168.0.99",
            macAddress = "FF:EE:DD:CC:BB:AA",
            isOnline = false,
            isProtected = false,
            isBlocked = false
        )

        viewModel.onDeleteClicked(deviceUi)
        assertEquals(deviceUi, viewModel.uiState.value.selectedDeviceForDelete)

        viewModel.onDismissDelete()
        assertNull(viewModel.uiState.value.selectedDeviceForDelete)

        viewModel.onDeleteClicked(deviceUi)
        viewModel.events.test {
            viewModel.onConfirmDelete()
            advanceUntilIdle()

            assertEquals(99, deviceRepository.lastDeletedId)
            assertNull(viewModel.uiState.value.selectedDeviceForDelete)

            val event = awaitItem()
            assertTrue(event is DevicesEvent.ShowMessage)
            val msg = (event as DevicesEvent.ShowMessage).message as UiText.StringResource
            assertEquals(R.string.devices_success_deleted, msg.resId)
        }
    }
}
