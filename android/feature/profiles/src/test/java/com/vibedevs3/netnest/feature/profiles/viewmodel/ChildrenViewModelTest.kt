package com.vibedevs3.netnest.feature.profiles.viewmodel

import app.cash.turbine.test
import com.vibedevs3.netnest.core.ui.text.UiText
import com.vibedevs3.netnest.domain.auth.repository.AppSettingsRepository
import com.vibedevs3.netnest.domain.device.model.Device
import com.vibedevs3.netnest.domain.device.repository.DeviceRepository
import com.vibedevs3.netnest.domain.device.usecase.ObserveDevicesUseCase
import com.vibedevs3.netnest.domain.device.usecase.SyncDevicesUseCase
import com.vibedevs3.netnest.domain.device.usecase.UpdateDeviceUseCase
import com.vibedevs3.netnest.domain.policy.model.Policy
import com.vibedevs3.netnest.domain.policy.model.PolicyRule
import com.vibedevs3.netnest.domain.policy.repository.PolicyRepository
import com.vibedevs3.netnest.domain.policy.usecase.ObservePoliciesUseCase
import com.vibedevs3.netnest.domain.schedule.model.Schedule
import com.vibedevs3.netnest.domain.schedule.repository.ScheduleRepository
import com.vibedevs3.netnest.domain.schedule.usecase.ObserveSchedulesUseCase
import com.vibedevs3.netnest.feature.profiles.R
import com.vibedevs3.netnest.domain.profile.model.Profile
import com.vibedevs3.netnest.domain.profile.repository.ProfileRepository
import com.vibedevs3.netnest.domain.profile.usecase.CreateProfileUseCase
import com.vibedevs3.netnest.domain.profile.usecase.DeleteProfileUseCase
import com.vibedevs3.netnest.domain.profile.usecase.ObserveProfilesUseCase
import com.vibedevs3.netnest.domain.profile.usecase.SyncProfilesUseCase
import com.vibedevs3.netnest.domain.profile.usecase.UpdateProfileUseCase
import com.vibedevs3.netnest.feature.profiles.model.ChildrenEvent
import com.vibedevs3.netnest.feature.profiles.model.ChildrenUiState
import com.vibedevs3.netnest.feature.profiles.model.ProfileUiModel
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
class ChildrenViewModelTest {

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

    private class FakeProfileRepository : ProfileRepository {
        val profilesFlow = MutableStateFlow<List<Profile>>(emptyList())
        var syncResultToReturn: Result<Unit> = Result.success(Unit)
        var createResultToReturn: Result<Profile>? = null
        var updateResultToReturn: Result<Profile>? = null
        var deleteResultToReturn: Result<Unit> = Result.success(Unit)
        var syncCallCount = 0
        var lastCreatedName: String? = null
        var lastCreatedDesc: String? = null
        var lastCreatedPolicyId: Int? = null
        var lastUpdatedId: Int? = null
        var lastUpdatedName: String? = null
        var lastUpdatedDesc: String? = null
        var lastUpdatedEnabled: Boolean? = null
        var lastUpdatedPolicyId: Int? = null
        var lastDeletedId: Int? = null

        override fun observeProfiles(): Flow<List<Profile>> = profilesFlow

        override fun observeProfile(id: Int): Flow<Profile?> =
            profilesFlow.map { list -> list.find { it.id == id } }

        override suspend fun syncProfiles(): Result<Unit> {
            syncCallCount++
            return syncResultToReturn
        }

        override suspend fun createProfile(
            name: String,
            description: String?,
            enabled: Boolean,
            policyId: Int?
        ): Result<Profile> {
            lastCreatedName = name
            lastCreatedDesc = description
            lastCreatedPolicyId = policyId
            return createResultToReturn ?: Result.success(
                Profile(
                    id = 99,
                    name = name,
                    description = description,
                    enabled = enabled,
                    policyId = policyId,
                    createdAt = "2026-10-16T12:00:00Z",
                    updatedAt = "2026-10-16T12:00:00Z"
                )
            )
        }

        override suspend fun updateProfile(
            id: Int,
            name: String?,
            description: String?,
            enabled: Boolean?,
            policyId: Int?
        ): Result<Profile> {
            lastUpdatedId = id
            lastUpdatedName = name
            lastUpdatedDesc = description
            lastUpdatedEnabled = enabled
            lastUpdatedPolicyId = policyId
            return updateResultToReturn ?: Result.success(
                Profile(
                    id = id,
                    name = name ?: "Updated Name",
                    description = description,
                    enabled = enabled ?: true,
                    policyId = policyId,
                    createdAt = "2026-10-16T12:00:00Z",
                    updatedAt = "2026-10-16T12:00:00Z"
                )
            )
        }

        override suspend fun deleteProfile(id: Int): Result<Unit> {
            lastDeletedId = id
            return deleteResultToReturn
        }
    }

    private class FakeDeviceRepository : DeviceRepository {
        val devicesFlow = MutableStateFlow<List<Device>>(emptyList())

        override fun observeDevices(): Flow<List<Device>> = devicesFlow
        override suspend fun syncDevices(): Result<Unit> = Result.success(Unit)
        override suspend fun addDevice(device: Device): Result<Unit> = Result.success(Unit)
        override suspend fun updateDevice(
            id: Int,
            name: String?,
            customName: String?,
            profileId: Int?,
            overridePolicyId: Int?,
            enabled: Boolean?
        ): Result<Device> = Result.success(mockDevice(id = id, profileId = profileId))
        override suspend fun deleteDevice(id: Int): Result<Unit> = Result.success(Unit)
    }

    private class FakePolicyRepository : PolicyRepository {
        val policiesFlow = MutableStateFlow<List<Policy>>(emptyList())

        override fun observePolicies(): Flow<List<Policy>> = policiesFlow
        override fun observePolicy(id: Int): Flow<Policy?> = policiesFlow.map { it.find { p -> p.id == id } }
        override suspend fun syncPolicies(): Result<Unit> = Result.success(Unit)
        override suspend fun createPolicy(name: String, safeSearch: Boolean, safeBrowsing: Boolean, parentalControl: Boolean, rules: List<PolicyRule>): Result<Policy> =
            Result.success(Policy(id = 1, name = name, safeSearchEnabled = safeSearch, safeBrowsingEnabled = safeBrowsing, parentalControlEnabled = parentalControl, enabled = true, createdAt = "", updatedAt = ""))
        override suspend fun updatePolicy(id: Int, name: String?, safeSearch: Boolean?, safeBrowsing: Boolean?, parentalControl: Boolean?, enabled: Boolean?): Result<Policy> =
            Result.success(Policy(id = id, name = name ?: "", safeSearchEnabled = false, safeBrowsingEnabled = false, parentalControlEnabled = false, enabled = true, createdAt = "", updatedAt = ""))
        override suspend fun deletePolicy(id: Int): Result<Unit> = Result.success(Unit)
        override suspend fun addRule(policyId: Int, type: String, target: String, action: String): Result<PolicyRule> =
            Result.success(PolicyRule(id = 1, policyId = policyId, type = type, target = target, action = action))
        override suspend fun deleteRule(ruleId: Int): Result<Unit> = Result.success(Unit)
    }

    private class FakeScheduleRepository : ScheduleRepository {
        val schedulesFlow = MutableStateFlow<List<Schedule>>(emptyList())
        override fun observeSchedules(): Flow<List<Schedule>> = schedulesFlow.asStateFlow()
        override fun observeSchedule(id: Int): Flow<Schedule?> = schedulesFlow.map { it.find { s -> s.id == id } }
        override suspend fun syncSchedules(): Result<Unit> = Result.success(Unit)
        override suspend fun createSchedule(
            name: String, policyId: Int, days: String, startTime: String, endTime: String,
            timezone: String, enabled: Boolean, targetProfileId: Int?, targetDeviceId: Int?
        ): Result<Schedule> = Result.success(Schedule(1, name, policyId, days, startTime, endTime, timezone, enabled))
        override suspend fun updateSchedule(
            id: Int, name: String?, policyId: Int?, days: String?, startTime: String?,
            endTime: String?, timezone: String?, enabled: Boolean?, targetProfileId: Int?, targetDeviceId: Int?
        ): Result<Schedule> = Result.success(Schedule(id, name ?: "", policyId ?: 1, days ?: "", startTime ?: "", endTime ?: ""))
        override suspend fun deleteSchedule(id: Int): Result<Unit> = Result.success(Unit)
        override suspend fun toggleSchedule(id: Int, enabled: Boolean): Result<Schedule> = Result.success(Schedule(id, "", 1, "", "", "", enabled = enabled))
        override suspend fun pauseSchedule(id: Int, durationMinutes: Int): Result<Schedule> = Result.success(Schedule(id, "", 1, "", "", ""))
        override suspend fun resumeSchedule(id: Int): Result<Schedule> = Result.success(Schedule(id, "", 1, "", "", ""))
    }

    private lateinit var scheduleRepository: FakeScheduleRepository
    private lateinit var appSettingsRepository: FakeAppSettingsRepository
    private lateinit var profileRepository: FakeProfileRepository
    private lateinit var deviceRepository: FakeDeviceRepository
    private lateinit var policyRepository: FakePolicyRepository
    private lateinit var viewModel: ChildrenViewModel

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        appSettingsRepository = FakeAppSettingsRepository()
        profileRepository = FakeProfileRepository()
        deviceRepository = FakeDeviceRepository()
        policyRepository = FakePolicyRepository()
        scheduleRepository = FakeScheduleRepository()
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(): ChildrenViewModel {
        return ChildrenViewModel(
            observeProfilesUseCase = ObserveProfilesUseCase(profileRepository),
            syncProfilesUseCase = SyncProfilesUseCase(profileRepository),
            createProfileUseCase = CreateProfileUseCase(profileRepository),
            updateProfileUseCase = UpdateProfileUseCase(profileRepository),
            deleteProfileUseCase = DeleteProfileUseCase(profileRepository),
            observeDevicesUseCase = ObserveDevicesUseCase(deviceRepository),
            syncDevicesUseCase = SyncDevicesUseCase(deviceRepository),
            updateDeviceUseCase = UpdateDeviceUseCase(deviceRepository),
            observePoliciesUseCase = ObservePoliciesUseCase(policyRepository),
            observeSchedulesUseCase = ObserveSchedulesUseCase(scheduleRepository),
            appSettingsRepository = appSettingsRepository
        )
    }

    @Test
    fun `initial state is not connected when boxBaseUrl is null`() = runTest {
        viewModel = createViewModel()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isBoxConnected)
        assertEquals(0, profileRepository.syncCallCount)
    }

    @Test
    fun `when boxBaseUrl is set, triggers initial sync and updates isBoxConnected`() = runTest {
        appSettingsRepository.storedUrl.value = "http://192.168.1.100:8080"
        viewModel = createViewModel()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isBoxConnected)
        assertEquals(1, profileRepository.syncCallCount)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `combines profiles and devices correctly, counting linked devices per profile`() = runTest {
        viewModel = createViewModel()

        profileRepository.profilesFlow.value = listOf(
            Profile(
                id = 1,
                name = "Ayaan",
                description = "Age 8",
                enabled = true,
                policyId = 101,
                createdAt = "2026-10-16",
                updatedAt = "2026-10-16"
            ),
            Profile(
                id = 2,
                name = "Zara",
                description = "Teen",
                enabled = false,
                policyId = null,
                createdAt = "2026-10-16",
                updatedAt = "2026-10-16"
            )
        )

        deviceRepository.devicesFlow.value = listOf(
            mockDevice(id = 10, profileId = 1),
            mockDevice(id = 11, profileId = 1),
            mockDevice(id = 12, profileId = 2)
        )

        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(2, state.profiles.size)

        val ayaan = state.profiles[0]
        assertEquals(1, ayaan.id)
        assertEquals("Ayaan", ayaan.name)
        assertEquals("A", ayaan.avatarInitial)
        assertTrue(ayaan.isProtected)
        assertEquals(2, ayaan.linkedDeviceCount)
        assertEquals(2, ayaan.linkedDevices.size)
        assertEquals("Device 10", ayaan.linkedDevices[0].name)
        assertEquals("generic", ayaan.linkedDevices[0].category)

        val zara = state.profiles[1]
        assertEquals(2, zara.id)
        assertEquals("Zara", zara.name)
        assertEquals("Z", zara.avatarInitial)
        assertFalse(zara.isProtected)
        assertEquals(1, zara.linkedDeviceCount)
    }

    @Test
    fun `combines profiles and devices mapping device category onto linkedDevices for icon resolution`() = runTest {
        viewModel = createViewModel()

        profileRepository.profilesFlow.value = listOf(
            Profile(
                id = 1,
                name = "Ayaan",
                description = "Age 8",
                enabled = true,
                policyId = null,
                createdAt = "2026-10-16",
                updatedAt = "2026-10-16"
            )
        )

        deviceRepository.devicesFlow.value = listOf(
            mockDevice(id = 1, profileId = 1, category = "phone"),
            mockDevice(id = 2, profileId = 1, category = "laptop"),
            mockDevice(id = 3, profileId = 1, category = "smart_tv")
        )

        advanceUntilIdle()

        val state = viewModel.uiState.value
        val profile = state.profiles.first()
        assertEquals(3, profile.linkedDevices.size)
        assertEquals("phone", profile.linkedDevices[0].category)
        assertEquals("laptop", profile.linkedDevices[1].category)
        assertEquals("smart_tv", profile.linkedDevices[2].category)
    }

    @Test
    fun `refreshProfiles sets isRefreshing and handles failure`() = runTest {
        appSettingsRepository.storedUrl.value = "http://192.168.1.100:8080"
        profileRepository.syncResultToReturn = Result.failure(IOException("Box unreachable"))
        viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.refreshProfiles(isInitial = false)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isRefreshing)
        assertNotNull(viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `onConnectBoxClicked emits NavigateToConnectBox event`() = runTest {
        viewModel = createViewModel()

        viewModel.events.test {
            viewModel.onConnectBoxClicked()
            assertEquals(ChildrenEvent.NavigateToConnectBox, awaitItem())
        }
    }

    @Test
    fun `create profile flow opens dialog, updates inputs, and successfully creates`() = runTest {
        viewModel = createViewModel()

        viewModel.onShowCreateClicked()
        assertTrue(viewModel.uiState.value.showCreateDialog)

        viewModel.onCreateNameChanged("Safwan")
        viewModel.onCreateDescChanged("School Tablet")
        assertEquals("Safwan", viewModel.uiState.value.createNameInput)
        assertEquals("School Tablet", viewModel.uiState.value.createDescInput)

        viewModel.events.test {
            viewModel.onConfirmCreate()
            advanceUntilIdle()

            assertEquals("Safwan", profileRepository.lastCreatedName)
            assertEquals("School Tablet", profileRepository.lastCreatedDesc)
            assertFalse(viewModel.uiState.value.showCreateDialog)

            val event = awaitItem()
            assertTrue(event is ChildrenEvent.ShowMessage)
        }
    }

    @Test
    fun `onConfirmCreate with blank name does not call use case`() = runTest {
        viewModel = createViewModel()
        viewModel.onShowCreateClicked()
        viewModel.onCreateNameChanged("   ")

        viewModel.onConfirmCreate()
        advanceUntilIdle()

        assertNull(profileRepository.lastCreatedName)
        assertTrue(viewModel.uiState.value.showCreateDialog)
    }

    @Test
    fun `edit profile flow opens dialog and updates profile`() = runTest {
        viewModel = createViewModel()
        val targetProfile = ProfileUiModel(
            id = 1,
            name = "Old Name",
            description = "Old Desc",
            isProtected = true,
            policyId = null,
            linkedDeviceCount = 0,
            avatarInitial = "O",
            avatarColorIndex = 0
        )

        viewModel.onEditClicked(targetProfile)
        assertEquals(targetProfile, viewModel.uiState.value.selectedProfileForEdit)
        assertEquals("Old Name", viewModel.uiState.value.editNameInput)
        assertEquals("Old Desc", viewModel.uiState.value.editDescInput)

        viewModel.onEditNameChanged("New Name")
        viewModel.onEditDescChanged("New Desc")

        viewModel.events.test {
            viewModel.onConfirmEdit()
            advanceUntilIdle()

            assertEquals(1, profileRepository.lastUpdatedId)
            assertEquals("New Name", profileRepository.lastUpdatedName)
            assertEquals("New Desc", profileRepository.lastUpdatedDesc)
            assertNull(viewModel.uiState.value.selectedProfileForEdit)

            val event = awaitItem()
            assertTrue(event is ChildrenEvent.ShowMessage)
        }
    }

    @Test
    fun `onToggleProtection calls updateProfileUseCase with enabled flag`() = runTest {
        viewModel = createViewModel()
        val targetProfile = ProfileUiModel(
            id = 1,
            name = "Profile",
            description = null,
            isProtected = true,
            policyId = null,
            linkedDeviceCount = 0,
            avatarInitial = "P",
            avatarColorIndex = 1
        )

        viewModel.onToggleProtection(targetProfile, false)
        advanceUntilIdle()

        assertEquals(1, profileRepository.lastUpdatedId)
        assertEquals(false, profileRepository.lastUpdatedEnabled)
    }

    @Test
    fun `delete profile flow confirms and deletes profile`() = runTest {
        viewModel = createViewModel()
        val targetProfile = ProfileUiModel(
            id = 1,
            name = "Delete Me",
            description = null,
            isProtected = true,
            policyId = null,
            linkedDeviceCount = 0,
            avatarInitial = "D",
            avatarColorIndex = 2
        )

        viewModel.onDeleteClicked(targetProfile)
        assertEquals(targetProfile, viewModel.uiState.value.selectedProfileForDelete)

        viewModel.events.test {
            viewModel.onConfirmDelete()
            advanceUntilIdle()

            assertEquals(1, profileRepository.lastDeletedId)
            assertNull(viewModel.uiState.value.selectedProfileForDelete)

            val event = awaitItem()
            assertTrue(event is ChildrenEvent.ShowMessage)
        }
    }

    @Test
    fun `persisted data maps policyName when profile has policyId`() = runTest {
        policyRepository.policiesFlow.value = listOf(
            Policy(
                id = 10,
                name = "Strict Study Policy",
                safeSearchEnabled = true,
                safeBrowsingEnabled = true,
                parentalControlEnabled = true,
                enabled = true,
                createdAt = "2026-10-16T12:00:00Z",
                updatedAt = "2026-10-16T12:00:00Z"
            )
        )
        profileRepository.profilesFlow.value = listOf(
            Profile(
                id = 1,
                name = "Alex",
                description = "Grade 5",
                enabled = true,
                policyId = 10,
                createdAt = "2026-10-16T12:00:00Z",
                updatedAt = "2026-10-16T12:00:00Z"
            )
        )

        viewModel = createViewModel()
        advanceUntilIdle()

        val uiProfiles = viewModel.uiState.value.profiles
        assertEquals(1, uiProfiles.size)
        assertEquals("Alex", uiProfiles[0].name)
        assertEquals(10, uiProfiles[0].policyId)
        assertEquals("Strict Study Policy", uiProfiles[0].policyName)
    }

    @Test
    fun `policies in repository are mapped to availablePolicies in UiState`() = runTest {
        policyRepository.policiesFlow.value = listOf(
            Policy(
                id = 5,
                name = "Bedtime Policy",
                safeSearchEnabled = true,
                safeBrowsingEnabled = true,
                parentalControlEnabled = true,
                enabled = true,
                createdAt = "2026-10-16T12:00:00Z",
                updatedAt = "2026-10-16T12:00:00Z"
            )
        )

        viewModel = createViewModel()
        advanceUntilIdle()

        val available = viewModel.uiState.value.availablePolicies
        assertEquals(1, available.size)
        assertEquals(5, available[0].id)
        assertEquals("Bedtime Policy", available[0].name)
    }

    @Test
    fun `onCreatePolicySelected updates createPolicyIdInput and passes to createProfile`() = runTest {
        viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onShowCreateClicked()
        viewModel.onCreateNameChanged("Sam")
        viewModel.onCreatePolicySelected(42)

        assertEquals(42, viewModel.uiState.value.createPolicyIdInput)

        viewModel.onConfirmCreate()
        advanceUntilIdle()

        assertEquals("Sam", profileRepository.lastCreatedName)
        assertEquals(42, profileRepository.lastCreatedPolicyId)
    }

    @Test
    fun `onEditPolicySelected updates editPolicyIdInput and passes to updateProfile`() = runTest {
        val profile = Profile(
            id = 1,
            name = "Sam",
            description = null,
            enabled = true,
            policyId = 10,
            createdAt = "2026-10-16T12:00:00Z",
            updatedAt = "2026-10-16T12:00:00Z"
        )
        profileRepository.profilesFlow.value = listOf(profile)

        viewModel = createViewModel()
        advanceUntilIdle()

        val uiProfile = viewModel.uiState.value.profiles.first()
        viewModel.onEditClicked(uiProfile)
        assertEquals(10, viewModel.uiState.value.editPolicyIdInput)

        viewModel.onEditPolicySelected(99)
        assertEquals(99, viewModel.uiState.value.editPolicyIdInput)

        viewModel.onConfirmEdit()
        advanceUntilIdle()

        assertEquals(1, profileRepository.lastUpdatedId)
        assertEquals(99, profileRepository.lastUpdatedPolicyId)
    }

    private companion object {
        fun mockDevice(id: Int, profileId: Int?, category: String = "generic"): Device {
            return Device(
                id = id,
                name = "Device $id",
                deviceCategory = category,
                ipAddress = "192.168.1.$id",
                networkIdentifier = "AA:BB:CC:DD:EE:$id",
                profileId = profileId,
                overridePolicyId = null,
                enabled = true,
                lastSeen = "2026-10-16T12:00:00Z",
                isOnline = true,
                createdAt = "2026-10-16T12:00:00Z",
                updatedAt = "2026-10-16T12:00:00Z"
            )
        }
    }
    @Test
    fun `maps active schedules, blocked app icons, and content filtering with custom domains`() = runTest {
        viewModel = createViewModel()

        val policy = Policy(
            id = 101,
            name = "Kids Policy",
            safeSearchEnabled = true,
            rules = listOf(
                PolicyRule(id = 1, policyId = 101, type = "SERVICE", target = "youtube", action = "BLOCK"),
                PolicyRule(id = 2, policyId = 101, type = "SERVICE", target = "tiktok", action = "BLOCK"),
                PolicyRule(id = 3, policyId = 101, type = "DOMAIN", target = "example.com", action = "BLOCK")
            )
        )
        val enabledSchedule = Schedule(
            id = 1,
            name = "Bedtime",
            policyId = 101,
            days = "0,1,2,3,4,5,6",
            startTime = "21:00",
            endTime = "07:00",
            enabled = true
        )
        val disabledSchedule = Schedule(
            id = 2,
            name = "Study Hours",
            policyId = 101,
            days = "0,1,2,3,4",
            startTime = "16:00",
            endTime = "18:00",
            enabled = false
        )

        profileRepository.profilesFlow.value = listOf(
            Profile(id = 1, name = "Ayaan", description = "Age 8", enabled = true, policyId = 101, createdAt = "2026-10-16", updatedAt = "2026-10-16")
        )
        policyRepository.policiesFlow.value = listOf(policy)
        scheduleRepository.schedulesFlow.value = listOf(enabledSchedule, disabledSchedule)

        advanceUntilIdle()

        val ayaan = viewModel.uiState.value.profiles.first()
        val overview = ayaan.overview
        assertTrue(overview.hasAnyActiveControls)

        // Blocked app icons
        assertEquals(2, overview.blockedAppIcons.size)
        assertTrue(overview.blockedAppIcons.contains(R.drawable.ic_logo_youtube))
        assertTrue(overview.blockedAppIcons.contains(R.drawable.ic_logo_tiktok))

        // Only enabled schedules are shown
        assertEquals(1, overview.activeSchedules.size)
        assertEquals("Bedtime", overview.activeSchedules.first().name)

        // Content filtering items are separated into distinct chips with actual names and + Custom Domain
        assertEquals(2, overview.contentFilters.size)
        assertTrue(overview.contentFilters.contains("SafeSearch"))
        assertTrue(overview.contentFilters.contains("+ Custom Domain"))
    }

    @Test
    fun `overview has no active controls when nothing is configured`() = runTest {
        viewModel = createViewModel()

        profileRepository.profilesFlow.value = listOf(
            Profile(id = 1, name = "Ayaan", description = "Age 8", enabled = true, policyId = null, createdAt = "2026-10-16", updatedAt = "2026-10-16")
        )

        advanceUntilIdle()

        val ayaan = viewModel.uiState.value.profiles.first()
        assertFalse(ayaan.overview.hasAnyActiveControls)
    }
}
