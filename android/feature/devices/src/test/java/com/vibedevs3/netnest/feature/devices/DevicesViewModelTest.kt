package com.vibedevs3.netnest.feature.devices

import app.cash.turbine.test
import com.vibedevs3.netnest.core.ui.text.UiText
import com.vibedevs3.netnest.domain.auth.repository.AppSettingsRepository
import com.vibedevs3.netnest.domain.device.model.Device
import com.vibedevs3.netnest.domain.device.repository.DeviceRepository
import com.vibedevs3.netnest.domain.device.usecase.ObserveDevicesUseCase
import com.vibedevs3.netnest.domain.device.usecase.SyncDevicesUseCase
import com.vibedevs3.netnest.domain.device.usecase.UpdateDeviceUseCase
import com.vibedevs3.netnest.domain.profile.model.Profile
import com.vibedevs3.netnest.domain.profile.repository.ProfileRepository
import com.vibedevs3.netnest.domain.profile.usecase.ObserveProfilesUseCase
import com.vibedevs3.netnest.feature.devices.model.DeviceUiModel
import com.vibedevs3.netnest.feature.devices.model.DevicesEvent
import com.vibedevs3.netnest.feature.devices.viewmodel.DevicesViewModel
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
        var lastUpdatedOverridePolicyId: Int? = null
        var lastUpdatedEnabled: Boolean? = null
        var lastDeletedId: Int? = null

        override fun observeDevices(): Flow<List<Device>> = devicesFlow

        override suspend fun syncDevices(): Result<Unit> {
            syncCallCount++
            return syncResultToReturn
        }

        override suspend fun addDevice(device: Device): Result<Unit> = Result.success(Unit)

        var lastUpdatedCustomName: String? = null
        override suspend fun updateDevice(
            id: Int,
            name: String?,
            customName: String?,
            profileId: Int?,
            overridePolicyId: Int?,
            enabled: Boolean?
        ): Result<Device> {
            lastUpdatedId = id
            lastUpdatedName = name
            lastUpdatedCustomName = customName
            lastUpdatedProfileId = profileId
            lastUpdatedOverridePolicyId = overridePolicyId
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
                isOnline = true,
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
        assertEquals("Tanvir's Phone", deviceUi.originalHostname)
        assertNotNull(deviceUi.firstSeenTime)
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
    fun `refreshDevices when the box answers 401 stays reachable`() = runTest {
        appSettingsRepository.storedUrl.value = "http://192.168.0.171:8000/api/v1/"
        val viewModel = createViewModel()
        advanceUntilIdle()

        deviceRepository.syncResultToReturn = Result.failure(HttpException("HTTP 401 Unauthorized"))

        viewModel.refreshDevices(isInitial = false)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isBoxReachable)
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
        assertFalse(state.isBoxReachable)
        assertFalse(state.isDeviceListFresh)
        val error = state.errorMessage as UiText.StringResource
        assertEquals(R.string.devices_error_sync_failed, error.resId)

        viewModel.onDismissError()
        assertNull(viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `refreshDevices failure never leaves stale devices marked online`() = runTest {
        appSettingsRepository.storedUrl.value = "http://192.168.0.171:8000/api/v1/"
        deviceRepository.devicesFlow.value = listOf(
            Device(
                id = 1,
                name = "Phone",
                ipAddress = "192.168.0.105",
                networkIdentifier = "AA:BB:CC:DD:EE:FF",
                profileId = null,
                overridePolicyId = null,
                enabled = true,
                lastSeen = "2026-10-16T12:00:00Z",
                isOnline = true,
                createdAt = "2026-10-16T00:00:00Z",
                updatedAt = "2026-10-16T12:00:00Z"
            )
        )
        val viewModel = createViewModel()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.devices.first().isOnline)

        deviceRepository.syncResultToReturn = Result.failure(IOException("offline"))
        viewModel.refreshDevices(isInitial = false)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.devices.first().isOnline)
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
            assertEquals(0, deviceRepository.lastUpdatedProfileId)
            assertNull(viewModel.uiState.value.selectedDeviceForProfileAssignment)

            val event = awaitItem()
            assertTrue(event is DevicesEvent.ShowMessage)
            val msg = (event as DevicesEvent.ShowMessage).message as UiText.StringResource
            assertEquals(R.string.devices_success_profile_assigned, msg.resId)
        }
    }

    @Test
    fun `devices uiState correctly differentiates assigned and unassigned devices for profile-centric filtering`() = runTest {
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
                name = "Assigned iPad",
                ipAddress = "192.168.0.105",
                networkIdentifier = "AA:BB:CC:DD:EE:01",
                profileId = 10,
                overridePolicyId = null,
                enabled = true,
                lastSeen = "2026-10-15T12:00:00Z",
                isOnline = true,
                createdAt = "2026-10-15T00:00:00Z",
                updatedAt = "2026-10-15T12:00:00Z"
            ),
            Device(
                id = 2,
                name = "Unassigned Smart TV",
                ipAddress = "192.168.0.106",
                networkIdentifier = "AA:BB:CC:DD:EE:02",
                profileId = null,
                overridePolicyId = null,
                enabled = true,
                lastSeen = "2026-10-15T12:00:00Z",
                isOnline = true,
                createdAt = "2026-10-15T00:00:00Z",
                updatedAt = "2026-10-15T12:00:00Z"
            )
        )

        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(2, state.devices.size)
        val assigned = state.devices.first { it.id == 1 }
        val unassigned = state.devices.first { it.id == 2 }

        assertEquals(10, assigned.assignedProfileId)
        assertEquals("Tanvir", assigned.assignedProfileName)
        assertNull(unassigned.assignedProfileId)
        assertNull(unassigned.assignedProfileName)
    }


    @Test
    fun `device model recognition hierarchy and rename correctly updates both name and customName`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        // Uncustomized device with detected model
        val uncustomizedDevice = Device(
            id = 10,
            name = "LG Smart TV (.196)",
            customName = null,
            brand = "LG Electronics",
            model = "43UP7550PTC",
            deviceCategory = "smart_tv",
            confidenceScore = 0.95f,
            ipAddress = "192.168.0.196",
            networkIdentifier = "00:11:22:33:44:55",
            profileId = null,
            overridePolicyId = null,
            enabled = true,
            lastSeen = "2026-10-17T00:00:00Z",
            createdAt = "2026-10-17T00:00:00Z",
            updatedAt = "2026-10-17T00:00:00Z"
        )

        // Customized device: user named it "Living Room TV", underlying model is 43UP7550PTC
        val customizedDevice = Device(
            id = 11,
            name = "Living Room TV",
            customName = "Living Room TV",
            brand = "LG Electronics",
            model = "43UP7550PTC",
            deviceCategory = "smart_tv",
            confidenceScore = 0.95f,
            ipAddress = "192.168.0.196",
            networkIdentifier = "00:11:22:33:44:55",
            profileId = null,
            overridePolicyId = null,
            enabled = true,
            lastSeen = "2026-10-17T00:00:00Z",
            createdAt = "2026-10-17T00:00:00Z",
            updatedAt = "2026-10-17T00:00:00Z"
        )

        deviceRepository.devicesFlow.value = listOf(uncustomizedDevice, customizedDevice)
        advanceUntilIdle()

        val uiDevices = viewModel.uiState.value.devices
        assertEquals(2, uiDevices.size)

        // Verify uncustomized device: headline is detected model, secondaryModel is null
        val uncustomizedUi = uiDevices[0]
        assertEquals("43UP7550PTC", uncustomizedUi.headline)
        assertNull(uncustomizedUi.secondaryModel)
        assertEquals("smart_tv", uncustomizedUi.deviceCategory)

        // Verify customized device: headline is custom name, secondaryModel is detected model
        val customizedUi = uiDevices[1]
        assertEquals("Living Room TV", customizedUi.headline)
        assertEquals("43UP7550PTC", customizedUi.secondaryModel)

        // Test rename interaction
        viewModel.onRenameClicked(uncustomizedUi)
        assertEquals("43UP7550PTC", viewModel.uiState.value.renameInput)

        viewModel.onRenameInputChanged("Family OLED")
        viewModel.onConfirmRename()
        advanceUntilIdle()

        assertEquals(10, deviceRepository.lastUpdatedId)
        assertEquals("Family OLED", deviceRepository.lastUpdatedName)
        assertEquals("Family OLED", deviceRepository.lastUpdatedCustomName)
    }

    @Test
    fun `onDeviceClicked sets selectedDeviceForDetail in uiState`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        val deviceUi = DeviceUiModel(
            id = 10,
            name = "Test Laptop",
            ipAddress = "192.168.0.50",
            macAddress = "AA:BB:CC:DD:EE:FF",
            isOnline = true,
            isProtected = true,
            isBlocked = false
        )

        assertNull(viewModel.uiState.value.selectedDeviceForDetail)
        viewModel.onDeviceClicked(deviceUi)
        assertEquals(deviceUi, viewModel.uiState.value.selectedDeviceForDetail)

        viewModel.onDismissDetail()
        assertNull(viewModel.uiState.value.selectedDeviceForDetail)
    }

    @Test
    fun `observePersistedData updates selectedDeviceForDetail when device updates in repository`() = runTest {
        val initialDevice = Device(
            id = 15,
            name = "Original Name",
            networkIdentifier = "11:22:33:44:55:66",
            ipAddress = "192.168.0.15",
            profileId = null,
            overridePolicyId = null,
            enabled = true,
            deviceCategory = "smartphone",
            lastSeen = "2026-10-15T12:00:00Z",
            createdAt = "2026-10-15T00:00:00Z",
            updatedAt = "2026-10-15T12:00:00Z"
        )
        deviceRepository.devicesFlow.value = listOf(initialDevice)

        val viewModel = createViewModel()
        advanceUntilIdle()

        val selectedUi = viewModel.uiState.value.devices.first()
        viewModel.onDeviceClicked(selectedUi)
        assertEquals("Original Name", viewModel.uiState.value.selectedDeviceForDetail?.headline)

        // Update device in repository (e.g. renamed)
        val updatedDevice = initialDevice.copy(name = "Updated Phone Name", customName = "Updated Phone Name")
        deviceRepository.devicesFlow.value = listOf(updatedDevice)
        advanceUntilIdle()

        assertEquals("Updated Phone Name", viewModel.uiState.value.selectedDeviceForDetail?.headline)
    }

    @Test
    fun `formatDeviceCategory returns clean human-friendly titles for all hardware categories`() {
        assertEquals("Smartphone", com.vibedevs3.netnest.feature.devices.model.formatDeviceCategory("smartphone"))
        assertEquals("Smart TV", com.vibedevs3.netnest.feature.devices.model.formatDeviceCategory("smart_tv"))
        assertEquals("Laptop", com.vibedevs3.netnest.feature.devices.model.formatDeviceCategory("laptop"))
        assertEquals("Tablet", com.vibedevs3.netnest.feature.devices.model.formatDeviceCategory("tablet"))
        assertEquals("Computer", com.vibedevs3.netnest.feature.devices.model.formatDeviceCategory("desktop"))
        assertEquals("Gaming Console", com.vibedevs3.netnest.feature.devices.model.formatDeviceCategory("gaming_console"))
        assertEquals("Smart Speaker", com.vibedevs3.netnest.feature.devices.model.formatDeviceCategory("smart_speaker"))
        assertEquals("IoT Device", com.vibedevs3.netnest.feature.devices.model.formatDeviceCategory("iot"))
        assertEquals("Printer", com.vibedevs3.netnest.feature.devices.model.formatDeviceCategory("printer"))
        assertEquals("Network Device", com.vibedevs3.netnest.feature.devices.model.formatDeviceCategory("router"))
        assertEquals("Generic Device", com.vibedevs3.netnest.feature.devices.model.formatDeviceCategory("generic"))
    }

    @Test
    fun `onToggleProtection succeeds, updates device repository and emits success message`() = runTest {
        val initialDevice = Device(
            id = 21,
            name = "Child Tablet",
            networkIdentifier = "11:22:33:44:55:66",
            ipAddress = "192.168.0.21",
            profileId = null,
            overridePolicyId = null,
            enabled = false,
            deviceCategory = "tablet",
            lastSeen = "2026-10-15T12:00:00Z",
            createdAt = "2026-10-15T00:00:00Z",
            updatedAt = "2026-10-15T12:00:00Z"
        )
        deviceRepository.devicesFlow.value = listOf(initialDevice)

        val viewModel = createViewModel()
        advanceUntilIdle()

        val deviceUi = viewModel.uiState.value.devices.first()
        assertFalse(deviceUi.isProtected)

        viewModel.events.test {
            viewModel.onToggleProtection(deviceUi, true)
            advanceUntilIdle()

            assertEquals(21, deviceRepository.lastUpdatedId)
            assertEquals(true, deviceRepository.lastUpdatedEnabled)

            val event = awaitItem()
            assertTrue(event is DevicesEvent.ShowMessage)
            val msg = (event as DevicesEvent.ShowMessage).message as UiText.StringResource
            assertEquals(R.string.devices_protection_enabled, msg.resId)
        }
    }

    @Test
    fun `onToggleProtection fails, reverts optimistic state and emits error message`() = runTest {
        val initialDevice = Device(
            id = 22,
            name = "Guest Phone",
            networkIdentifier = "22:33:44:55:66:77",
            ipAddress = "192.168.0.22",
            profileId = null,
            overridePolicyId = null,
            enabled = false,
            deviceCategory = "smartphone",
            lastSeen = "2026-10-15T12:00:00Z",
            createdAt = "2026-10-15T00:00:00Z",
            updatedAt = "2026-10-15T12:00:00Z"
        )
        deviceRepository.devicesFlow.value = listOf(initialDevice)
        deviceRepository.updateResultToReturn = Result.failure(IOException("Box unreachable"))

        val viewModel = createViewModel()
        advanceUntilIdle()

        val deviceUi = viewModel.uiState.value.devices.first()

        viewModel.events.test {
            viewModel.onToggleProtection(deviceUi, true)
            advanceUntilIdle()

            val updatedUi = viewModel.uiState.value.devices.first()
            assertFalse(updatedUi.isProtected)

            val event = awaitItem()
            assertTrue(event is DevicesEvent.ShowMessage)
            val msg = (event as DevicesEvent.ShowMessage).message as UiText.StringResource
            assertEquals(R.string.devices_error_update_failed, msg.resId)
        }
    }

    private class HttpException(message: String) : Exception(message)
}