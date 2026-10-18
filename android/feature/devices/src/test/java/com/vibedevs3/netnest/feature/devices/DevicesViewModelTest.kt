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
import com.vibedevs3.netnest.domain.policy.model.Policy
import com.vibedevs3.netnest.domain.policy.model.PolicyRule
import com.vibedevs3.netnest.domain.policy.repository.PolicyRepository
import com.vibedevs3.netnest.domain.policy.usecase.ObservePoliciesUseCase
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

    private class FakePolicyRepository : PolicyRepository {
        val policiesFlow = MutableStateFlow<List<Policy>>(emptyList())

        override fun observePolicies(): Flow<List<Policy>> = policiesFlow

        override fun observePolicy(id: Int): Flow<Policy?> = policiesFlow.map { it.find { p -> p.id == id } }

        override suspend fun syncPolicies(): Result<Unit> = Result.success(Unit)

        override suspend fun createPolicy(
            name: String,
            safeSearch: Boolean,
            safeBrowsing: Boolean,
            parentalControl: Boolean,
            rules: List<PolicyRule>
        ): Result<Policy> = Result.success(Policy(1, name, safeSearch, safeBrowsing, parentalControl, true, emptyList(), "", ""))

        override suspend fun updatePolicy(
            id: Int,
            name: String?,
            safeSearch: Boolean?,
            safeBrowsing: Boolean?,
            parentalControl: Boolean?,
            enabled: Boolean?
        ): Result<Policy> = Result.success(Policy(id, name ?: "", false, false, false, true, emptyList(), "", ""))

        override suspend fun deletePolicy(id: Int): Result<Unit> = Result.success(Unit)

        override suspend fun addRule(policyId: Int, type: String, target: String, action: String): Result<PolicyRule> =
            Result.success(PolicyRule(1, policyId, type, target, action))

        override suspend fun deleteRule(ruleId: Int): Result<Unit> = Result.success(Unit)
    }

    private lateinit var appSettingsRepository: FakeAppSettingsRepository
    private lateinit var deviceRepository: FakeDeviceRepository
    private lateinit var profileRepository: FakeProfileRepository
    private lateinit var policyRepository: FakePolicyRepository

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        appSettingsRepository = FakeAppSettingsRepository()
        deviceRepository = FakeDeviceRepository()
        profileRepository = FakeProfileRepository()
        policyRepository = FakePolicyRepository()
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(): DevicesViewModel {
        return DevicesViewModel(
            observeDevicesUseCase = ObserveDevicesUseCase(deviceRepository),
            observeProfilesUseCase = ObserveProfilesUseCase(profileRepository),
            observePoliciesUseCase = ObservePoliciesUseCase(policyRepository),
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
    fun `when policies exist in repository, uiState maps policies and device overridePolicyName correctly`() = runTest {
        appSettingsRepository.storedUrl.value = "http://192.168.0.171:8000/api/v1/"
        policyRepository.policiesFlow.value = listOf(
            Policy(
                id = 5,
                name = "Strict Kids Policy",
                safeSearchEnabled = true,
                safeBrowsingEnabled = true,
                parentalControlEnabled = true,
                enabled = true,
                createdAt = "2026-10-15T00:00:00Z",
                updatedAt = "2026-10-15T00:00:00Z"
            )
        )
        deviceRepository.devicesFlow.value = listOf(
            Device(
                id = 1,
                name = "Kid Tablet",
                ipAddress = "192.168.0.105",
                networkIdentifier = "AA:BB:CC:DD:EE:FF",
                profileId = null,
                overridePolicyId = 5,
                enabled = true,
                lastSeen = "2026-10-15T12:00:00Z",
                createdAt = "2026-10-15T00:00:00Z",
                updatedAt = "2026-10-15T12:00:00Z"
            )
        )

        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(1, state.policies.size)
        assertEquals(5, state.policies.first().id)
        assertEquals("Strict Kids Policy", state.policies.first().name)

        val deviceUi = state.devices.first()
        assertEquals(5, deviceUi.overridePolicyId)
        assertEquals("Strict Kids Policy", deviceUi.overridePolicyName)
    }

    @Test
    fun `onAssignPolicyOverrideClicked and onDismissAssignPolicyOverride manage policy override state properly`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        val deviceUi = DeviceUiModel(
            id = 42,
            name = "Kid Tablet",
            ipAddress = "192.168.0.88",
            macAddress = "00:11:22:33:44:55",
            isOnline = true,
            isProtected = true,
            isBlocked = false
        )

        viewModel.onAssignPolicyOverrideClicked(deviceUi)
        assertEquals(deviceUi, viewModel.uiState.value.selectedDeviceForPolicyOverride)

        viewModel.onDismissAssignPolicyOverride()
        assertNull(viewModel.uiState.value.selectedDeviceForPolicyOverride)
        assertFalse(viewModel.uiState.value.isAssigningPolicyOverride)
    }

    @Test
    fun `onConfirmAssignPolicyOverride with policyId calls updateDevice with overridePolicyId and emits success event`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        val deviceUi = DeviceUiModel(
            id = 42,
            name = "Kid Tablet",
            ipAddress = "192.168.0.88",
            macAddress = "00:11:22:33:44:55",
            isOnline = true,
            isProtected = true,
            isBlocked = false
        )

        viewModel.onAssignPolicyOverrideClicked(deviceUi)
        viewModel.events.test {
            viewModel.onConfirmAssignPolicyOverride(policyId = 7)
            advanceUntilIdle()

            assertEquals(42, deviceRepository.lastUpdatedId)
            assertEquals(7, deviceRepository.lastUpdatedOverridePolicyId)
            assertNull(viewModel.uiState.value.selectedDeviceForPolicyOverride)

            val event = awaitItem()
            assertTrue(event is DevicesEvent.ShowMessage)
            val msg = (event as DevicesEvent.ShowMessage).message as UiText.StringResource
            assertEquals(R.string.devices_success_policy_override_assigned, msg.resId)
        }
    }

    @Test
    fun `onConfirmAssignPolicyOverride with null calls updateDevice with overridePolicyId 0 to clear override`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        val deviceUi = DeviceUiModel(
            id = 42,
            name = "Kid Tablet",
            ipAddress = "192.168.0.88",
            macAddress = "00:11:22:33:44:55",
            isOnline = true,
            isProtected = true,
            isBlocked = false,
            overridePolicyId = 7,
            overridePolicyName = "Teen Policy"
        )

        viewModel.onAssignPolicyOverrideClicked(deviceUi)
        viewModel.events.test {
            viewModel.onConfirmAssignPolicyOverride(policyId = null)
            advanceUntilIdle()

            assertEquals(42, deviceRepository.lastUpdatedId)
            assertEquals(0, deviceRepository.lastUpdatedOverridePolicyId)
            assertNull(viewModel.uiState.value.selectedDeviceForPolicyOverride)

            val event = awaitItem()
            assertTrue(event is DevicesEvent.ShowMessage)
            val msg = (event as DevicesEvent.ShowMessage).message as UiText.StringResource
            assertEquals(R.string.devices_success_policy_override_assigned, msg.resId)
        }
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
}

