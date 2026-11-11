package com.vibedevs3.netnest.feature.profiles.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.vibedevs3.netnest.domain.device.model.Device
import com.vibedevs3.netnest.domain.device.repository.DeviceRepository
import com.vibedevs3.netnest.domain.device.usecase.ObserveDevicesUseCase
import com.vibedevs3.netnest.domain.device.usecase.SyncDevicesUseCase
import com.vibedevs3.netnest.domain.device.usecase.UpdateDeviceUseCase
import com.vibedevs3.netnest.domain.policy.model.Policy
import com.vibedevs3.netnest.domain.policy.model.PolicyRule
import com.vibedevs3.netnest.domain.policy.repository.PolicyRepository
import com.vibedevs3.netnest.domain.policy.usecase.AddPolicyRuleUseCase
import com.vibedevs3.netnest.domain.policy.usecase.CreatePolicyUseCase
import com.vibedevs3.netnest.domain.policy.usecase.DeletePolicyRuleUseCase
import com.vibedevs3.netnest.domain.policy.usecase.ObservePoliciesUseCase
import com.vibedevs3.netnest.domain.policy.usecase.SyncPoliciesUseCase
import com.vibedevs3.netnest.domain.profile.model.Profile
import com.vibedevs3.netnest.domain.profile.repository.CompanionPairingRepository
import com.vibedevs3.netnest.domain.profile.repository.ProfileRepository
import com.vibedevs3.netnest.domain.profile.usecase.DeleteProfileUseCase
import com.vibedevs3.netnest.domain.profile.usecase.ObserveProfileUseCase
import com.vibedevs3.netnest.domain.profile.usecase.ObserveProfilesUseCase
import com.vibedevs3.netnest.domain.profile.usecase.UpdateProfileUseCase
import com.vibedevs3.netnest.domain.schedule.model.Schedule
import com.vibedevs3.netnest.domain.schedule.repository.ScheduleRepository
import com.vibedevs3.netnest.domain.schedule.usecase.CreateScheduleUseCase
import com.vibedevs3.netnest.domain.schedule.usecase.DeleteScheduleUseCase
import com.vibedevs3.netnest.domain.schedule.usecase.ObserveSchedulesUseCase
import com.vibedevs3.netnest.domain.schedule.usecase.PauseScheduleUseCase
import com.vibedevs3.netnest.domain.schedule.usecase.ResumeScheduleUseCase
import com.vibedevs3.netnest.domain.schedule.usecase.SyncSchedulesUseCase
import com.vibedevs3.netnest.domain.schedule.usecase.ToggleScheduleUseCase
import app.cash.turbine.test
import com.vibedevs3.netnest.core.ui.text.UiText
import com.vibedevs3.netnest.domain.auth.repository.AppSettingsRepository
import com.vibedevs3.netnest.feature.profiles.model.ChildProfileEvent
import com.vibedevs3.netnest.feature.profiles.model.ChildProfileUiState
import com.vibedevs3.netnest.feature.profiles.model.CompanionPairingStep
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ChildProfileViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private class FakeAppSettingsRepository : AppSettingsRepository {
        val storedUrl = MutableStateFlow<String?>("http://192.168.0.171:8000/api/v1/")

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
        var lastUpdatedEnabled: Boolean? = null
        var lastUpdatedPolicyId: Int? = null

        override fun observeProfiles(): Flow<List<Profile>> = profilesFlow.asStateFlow()

        override fun observeProfile(id: Int): Flow<Profile?> =
            profilesFlow.asStateFlow().map { list -> list.find { it.id == id } }

        override suspend fun syncProfiles(): Result<Unit> = Result.success(Unit)

        override suspend fun createProfile(
            name: String,
            description: String?,
            enabled: Boolean,
            policyId: Int?
        ): Result<Profile> {
            val p = Profile(1, name, description, enabled, policyId, "", "")
            profilesFlow.value = profilesFlow.value + p
            return Result.success(p)
        }

        override suspend fun updateProfile(
            id: Int,
            name: String?,
            description: String?,
            enabled: Boolean?,
            policyId: Int?
        ): Result<Profile> {
            lastUpdatedEnabled = enabled
            lastUpdatedPolicyId = policyId
            val existing = profilesFlow.value.find { it.id == id }
                ?: Profile(id, name ?: "Child", description, enabled ?: true, policyId, "", "")
            val updated = existing.copy(
                name = name ?: existing.name,
                description = description ?: existing.description,
                enabled = enabled ?: existing.enabled,
                policyId = policyId ?: existing.policyId
            )
            profilesFlow.value = profilesFlow.value.map { if (it.id == id) updated else it }
            return Result.success(updated)
        }

        override suspend fun deleteProfile(id: Int): Result<Unit> {
            profilesFlow.value = profilesFlow.value.filter { it.id != id }
            return Result.success(Unit)
        }
    }

    private class FakeDeviceRepository : DeviceRepository {
        val devicesFlow = MutableStateFlow<List<Device>>(emptyList())
        val updatedDevices = mutableListOf<Pair<Int, Int?>>()
        var shouldFailUpdate = false

        override fun observeDevices(): Flow<List<Device>> = devicesFlow.asStateFlow()
        override suspend fun syncDevices(): Result<Unit> = Result.success(Unit)
        override suspend fun addDevice(device: Device): Result<Unit> {
            devicesFlow.value = devicesFlow.value + device
            return Result.success(Unit)
        }
        override suspend fun updateDevice(
            id: Int,
            name: String?,
            customName: String?,
            profileId: Int?,
            overridePolicyId: Int?,
            enabled: Boolean?
        ): Result<Device> {
            if (shouldFailUpdate) return Result.failure(Exception("Update failed"))
            updatedDevices.add(id to profileId)
            val dev = devicesFlow.value.find { it.id == id } ?: devicesFlow.value.first()
            val updated = dev.copy(profileId = profileId)
            devicesFlow.value = devicesFlow.value.map { if (it.id == id) updated else it }
            return Result.success(updated)
        }
        override suspend fun deleteDevice(id: Int): Result<Unit> = Result.success(Unit)
    }

    private class FakePolicyRepository : PolicyRepository {
        val policiesFlow = MutableStateFlow<List<Policy>>(emptyList())
        var lastAddedRuleTarget: String? = null
        var lastDeletedRuleId: Int? = null
        var createPolicyCalled = false

        override fun observePolicies(): Flow<List<Policy>> = policiesFlow.asStateFlow()
        override fun observePolicy(id: Int): Flow<Policy?> =
            policiesFlow.asStateFlow().map { it.find { p -> p.id == id } }
        override suspend fun syncPolicies(): Result<Unit> = Result.success(Unit)
        override suspend fun createPolicy(
            name: String,
            safeSearch: Boolean,
            safeBrowsing: Boolean,
            parentalControl: Boolean,
            rules: List<PolicyRule>
        ): Result<Policy> {
            createPolicyCalled = true
            val p = Policy(10, name, safeSearch, safeBrowsing, parentalControl, true, rules)
            policiesFlow.value = policiesFlow.value + p
            return Result.success(p)
        }
        override suspend fun updatePolicy(
            id: Int,
            name: String?,
            safeSearch: Boolean?,
            safeBrowsing: Boolean?,
            parentalControl: Boolean?,
            enabled: Boolean?
        ): Result<Policy> = Result.success(policiesFlow.value.first())
        override suspend fun deletePolicy(id: Int): Result<Unit> = Result.success(Unit)

        var shouldFailAddRule = false
        var shouldAutoUpdateFlow = true

        override suspend fun addRule(
            policyId: Int,
            type: String,
            target: String,
            action: String
        ): Result<PolicyRule> {
            if (shouldFailAddRule) {
                return Result.failure(Exception("Network error adding rule"))
            }
            lastAddedRuleTarget = target
            val newRule = PolicyRule(100, policyId, type, target, action, true)
            if (shouldAutoUpdateFlow) {
                policiesFlow.value = policiesFlow.value.map { pol ->
                    if (pol.id == policyId) pol.copy(rules = pol.rules + newRule) else pol
                }
            }
            return Result.success(newRule)
        }

        override suspend fun deleteRule(ruleId: Int): Result<Unit> {
            lastDeletedRuleId = ruleId
            policiesFlow.value = policiesFlow.value.map { pol ->
                pol.copy(rules = pol.rules.filter { it.id != ruleId })
            }
            return Result.success(Unit)
        }
    }

    private class FakeScheduleRepository : ScheduleRepository {
        val schedulesFlow = MutableStateFlow<List<Schedule>>(emptyList())
        var lastCreatedName: String? = null
        var lastDeletedId: Int? = null
        var lastToggledEnabled: Boolean? = null
        var lastPausedId: Int? = null
        var lastPausedDuration: Int? = null
        var lastResumedId: Int? = null

        override fun observeSchedules(): Flow<List<Schedule>> = schedulesFlow.asStateFlow()
        override fun observeSchedule(id: Int): Flow<Schedule?> =
            schedulesFlow.asStateFlow().map { it.find { s -> s.id == id } }
        override suspend fun syncSchedules(): Result<Unit> = Result.success(Unit)

        override suspend fun createSchedule(
            name: String,
            policyId: Int,
            days: String,
            startTime: String,
            endTime: String,
            timezone: String,
            enabled: Boolean,
            targetProfileId: Int?,
            targetDeviceId: Int?
        ): Result<Schedule> {
            lastCreatedName = name
            val s = Schedule(200, name, policyId, days, startTime, endTime, timezone, enabled)
            schedulesFlow.value = schedulesFlow.value + s
            return Result.success(s)
        }

        override suspend fun updateSchedule(
            id: Int,
            name: String?,
            policyId: Int?,
            days: String?,
            startTime: String?,
            endTime: String?,
            timezone: String?,
            enabled: Boolean?,
            targetProfileId: Int?,
            targetDeviceId: Int?
        ): Result<Schedule> = Result.success(schedulesFlow.value.first())

        override suspend fun deleteSchedule(id: Int): Result<Unit> {
            lastDeletedId = id
            schedulesFlow.value = schedulesFlow.value.filter { it.id != id }
            return Result.success(Unit)
        }

        override suspend fun toggleSchedule(id: Int, enabled: Boolean): Result<Schedule> {
            lastToggledEnabled = enabled
            val existing = schedulesFlow.value.first { it.id == id }
            val updated = existing.copy(enabled = enabled)
            schedulesFlow.value = schedulesFlow.value.map { if (it.id == id) updated else it }
            return Result.success(updated)
        }

        override suspend fun pauseSchedule(id: Int, durationMinutes: Int): Result<Schedule> {
            lastPausedId = id
            lastPausedDuration = durationMinutes
            val existing = schedulesFlow.value.first { it.id == id }
            val updated = existing.copy(pausedUntil = System.currentTimeMillis() + durationMinutes * 60 * 1000L)
            schedulesFlow.value = schedulesFlow.value.map { if (it.id == id) updated else it }
            return Result.success(updated)
        }

        override suspend fun resumeSchedule(id: Int): Result<Schedule> {
            lastResumedId = id
            val existing = schedulesFlow.value.first { it.id == id }
            val updated = existing.copy(pausedUntil = null)
            schedulesFlow.value = schedulesFlow.value.map { if (it.id == id) updated else it }
            return Result.success(updated)
        }
    }

    private class FakeCompanionPairingRepository : CompanionPairingRepository {
        val pairedMap = mutableMapOf<Int, Boolean>()
        val pinMap = mutableMapOf<Int, String>()
        val deviceMap = mutableMapOf<Int, String?>()
        val pairedFlowMap = mutableMapOf<Int, MutableStateFlow<Boolean>>()
        val pinFlowMap = mutableMapOf<Int, MutableStateFlow<String>>()

        override fun isCompanionPaired(profileId: Int): Boolean = pairedMap[profileId] ?: false
        override fun setCompanionPaired(profileId: Int, isPaired: Boolean) {
            pairedMap[profileId] = isPaired
            pairedFlowMap.getOrPut(profileId) { MutableStateFlow(false) }.value = isPaired
        }
        override fun observeCompanionPaired(profileId: Int): Flow<Boolean> =
            pairedFlowMap.getOrPut(profileId) { MutableStateFlow(isCompanionPaired(profileId)) }

        override fun getCompanionPin(profileId: Int): String = pinMap[profileId] ?: ""
        override fun setCompanionPin(profileId: Int, pin: String) {
            pinMap[profileId] = pin
            pinFlowMap.getOrPut(profileId) { MutableStateFlow("") }.value = pin
        }
        override fun observeCompanionPin(profileId: Int): Flow<String> =
            pinFlowMap.getOrPut(profileId) { MutableStateFlow(getCompanionPin(profileId)) }

        override fun getCompanionDeviceName(profileId: Int): String? = deviceMap[profileId]
        override fun setCompanionDeviceName(profileId: Int, deviceName: String?) { deviceMap[profileId] = deviceName }
        override fun clearPairing(profileId: Int) {
            pairedMap.remove(profileId)
            deviceMap.remove(profileId)
            pairedFlowMap[profileId]?.value = false
            pinMap.remove(profileId)
            pinFlowMap[profileId]?.value = ""
        }
    }

    private lateinit var profileRepo: FakeProfileRepository
    private lateinit var deviceRepo: FakeDeviceRepository
    private lateinit var policyRepo: FakePolicyRepository
    private lateinit var scheduleRepo: FakeScheduleRepository
    private lateinit var appSettingsRepository: FakeAppSettingsRepository
    private lateinit var companionPairingRepo: FakeCompanionPairingRepository

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        profileRepo = FakeProfileRepository()
        deviceRepo = FakeDeviceRepository()
        policyRepo = FakePolicyRepository()
        scheduleRepo = FakeScheduleRepository()
        appSettingsRepository = FakeAppSettingsRepository()
        companionPairingRepo = FakeCompanionPairingRepository()

        val testProfile = Profile(1, "Alice", "Age 10", true, 10, "", "")
        profileRepo.profilesFlow.value = listOf(testProfile)

        val testDevice = Device(
            id = 5,
            name = "Alice Tablet",
            customName = null,
            brand = "Apple",
            model = "iPad",
            deviceCategory = "tablet",
            confidenceScore = 1.0f,
            ipAddress = "192.168.1.50",
            networkIdentifier = "AA:BB:CC",
            profileId = 1,
            overridePolicyId = null,
            enabled = true,
            lastSeen = "2026-10-29T10:00:00Z",
            createdAt = "2026-10-29T10:00:00Z",
            updatedAt = "2026-10-29T10:00:00Z"
        )
        deviceRepo.devicesFlow.value = listOf(testDevice)

        val testPolicy = Policy(
            id = 10,
            name = "Alice Policy",
            rules = listOf(
                PolicyRule(101, 10, "CATEGORY", "adult", "BLOCK", true)
            )
        )
        policyRepo.policiesFlow.value = listOf(testPolicy)

        val testSchedule = Schedule(
            id = 20,
            name = "Bedtime",
            policyId = 10,
            days = "0,1,2,3,4,5,6",
            startTime = "21:00",
            endTime = "07:00",
            enabled = true
        )
        scheduleRepo.schedulesFlow.value = listOf(testSchedule)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(profileId: Int = 1): ChildProfileViewModel {
        val handle = SavedStateHandle(mapOf("profileId" to profileId))
        return ChildProfileViewModel(
            observeProfileUseCase = ObserveProfileUseCase(profileRepo),
            observeProfilesUseCase = ObserveProfilesUseCase(profileRepo),
            observeDevicesUseCase = ObserveDevicesUseCase(deviceRepo),
            observePoliciesUseCase = ObservePoliciesUseCase(policyRepo),
            observeSchedulesUseCase = ObserveSchedulesUseCase(scheduleRepo),
            syncPoliciesUseCase = SyncPoliciesUseCase(policyRepo),
            syncSchedulesUseCase = SyncSchedulesUseCase(scheduleRepo),
            syncDevicesUseCase = SyncDevicesUseCase(deviceRepo),
            appSettingsRepository = appSettingsRepository,
            createPolicyUseCase = CreatePolicyUseCase(policyRepo),
            updateProfileUseCase = UpdateProfileUseCase(profileRepo),
            deleteProfileUseCase = DeleteProfileUseCase(profileRepo),
            updateDeviceUseCase = UpdateDeviceUseCase(deviceRepo),
            addPolicyRuleUseCase = AddPolicyRuleUseCase(policyRepo),
            deletePolicyRuleUseCase = DeletePolicyRuleUseCase(policyRepo),
            createScheduleUseCase = CreateScheduleUseCase(scheduleRepo),
            deleteScheduleUseCase = DeleteScheduleUseCase(scheduleRepo),
            toggleScheduleUseCase = ToggleScheduleUseCase(scheduleRepo),
            pauseScheduleUseCase = PauseScheduleUseCase(scheduleRepo),
            resumeScheduleUseCase = ResumeScheduleUseCase(scheduleRepo),
            companionPairingRepository = companionPairingRepo,
            savedStateHandle = handle
        )
    }

    @Test
    fun `initial state observes child profile, assigned devices, policy and schedules`() = runTest(testDispatcher) {
        val viewModel = createViewModel(1)
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals("Alice", state.childName)
        assertTrue(state.isProtected)
        assertEquals(1, state.assignedDevices.size)
        assertEquals("Alice Tablet", state.assignedDevices[0].name)
        assertNotNull(state.policy)
        assertEquals(1, state.schedules.size)
        assertEquals("Bedtime", state.schedules[0].name)
        assertTrue(state.isCategoryBlocked("adult"))
        assertFalse(state.isCategoryBlocked("gambling"))
    }

    @Test
    fun `toggleProtection updates child profile enabled state`() = runTest(testDispatcher) {
        val viewModel = createViewModel(1)
        testScheduler.advanceUntilIdle()

        viewModel.toggleProtection(false)
        testScheduler.advanceUntilIdle()

        assertEquals(false, profileRepo.lastUpdatedEnabled)
    }

    @Test
    fun `toggleCategory adds category BLOCK rule when blocked`() = runTest(testDispatcher) {
        val viewModel = createViewModel(1)
        testScheduler.advanceUntilIdle()

        viewModel.toggleCategory("gambling", true)
        testScheduler.advanceUntilIdle()

        assertEquals("gambling", policyRepo.lastAddedRuleTarget)
    }

    @Test
    fun `toggleCategory optimistically updates policy rules in uiState immediately when blocked`() = runTest(testDispatcher) {
        val viewModel = createViewModel(1)
        testScheduler.advanceUntilIdle()

        policyRepo.shouldAutoUpdateFlow = false
        assertFalse(viewModel.uiState.value.isCategoryBlocked("gambling"))

        viewModel.toggleCategory("gambling", true)
        testScheduler.advanceUntilIdle()

        assertEquals("gambling", policyRepo.lastAddedRuleTarget)
        assertTrue(viewModel.uiState.value.isCategoryBlocked("gambling"))
    }

    @Test
    fun `toggleCategory removes rule from uiState immediately when unblocked`() = runTest(testDispatcher) {
        val viewModel = createViewModel(1)
        testScheduler.advanceUntilIdle()

        policyRepo.shouldAutoUpdateFlow = false
        assertTrue(viewModel.uiState.value.isCategoryBlocked("adult"))

        viewModel.toggleCategory("adult", false)
        testScheduler.advanceUntilIdle()

        assertEquals(101, policyRepo.lastDeletedRuleId)
        assertFalse(viewModel.uiState.value.isCategoryBlocked("adult"))
    }

    @Test
    fun `toggleCategory auto-creates policy and turns on category when profile has null policyId`() = runTest(testDispatcher) {
        val childWithoutPolicy = Profile(id = 2, name = "Bob", description = "Age 8", enabled = true, policyId = null, createdAt = "", updatedAt = "")
        profileRepo.profilesFlow.value = listOf(childWithoutPolicy)
        policyRepo.policiesFlow.value = emptyList()
        policyRepo.shouldAutoUpdateFlow = false

        val viewModel = createViewModel(2)
        testScheduler.advanceUntilIdle()

        viewModel.toggleCategory("adult", true)
        testScheduler.advanceUntilIdle()

        assertTrue(policyRepo.createPolicyCalled)
        assertEquals("adult", policyRepo.lastAddedRuleTarget)
        assertTrue(viewModel.uiState.value.isCategoryBlocked("adult"))
    }

    @Test
    fun `toggleCategory reverts uiState and shows message when addPolicyRule fails`() = runTest(testDispatcher) {
        val viewModel = createViewModel(1)
        testScheduler.advanceUntilIdle()

        policyRepo.shouldFailAddRule = true
        assertFalse(viewModel.uiState.value.isCategoryBlocked("gambling"))

        viewModel.toggleCategory("gambling", true)
        testScheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isCategoryBlocked("gambling"))
        assertFalse(viewModel.uiState.value.isSavingRule)
    }

    @Test
    fun `toggleService optimistically updates uiState when blocked`() = runTest(testDispatcher) {
        val viewModel = createViewModel(1)
        testScheduler.advanceUntilIdle()

        policyRepo.shouldAutoUpdateFlow = false
        assertFalse(viewModel.uiState.value.isServiceBlocked("youtube"))

        viewModel.toggleService("youtube", true)
        testScheduler.advanceUntilIdle()

        assertEquals("youtube", policyRepo.lastAddedRuleTarget)
        assertTrue(viewModel.uiState.value.isServiceBlocked("youtube"))
    }

    @Test
    fun `toggleCategory deletes existing rule when unblocked`() = runTest(testDispatcher) {
        val viewModel = createViewModel(1)
        testScheduler.advanceUntilIdle()

        viewModel.toggleCategory("adult", false)
        testScheduler.advanceUntilIdle()

        assertEquals(101, policyRepo.lastDeletedRuleId)
    }

    @Test
    fun `addDomainRule adds custom DOMAIN BLOCK rule`() = runTest(testDispatcher) {
        val viewModel = createViewModel(1)
        testScheduler.advanceUntilIdle()

        viewModel.addDomainRule("tiktok.com", true)
        testScheduler.advanceUntilIdle()

        assertEquals("tiktok.com", policyRepo.lastAddedRuleTarget)
    }

    @Test
    fun `addDomainRule auto-creates policy and adds rule when profile has null policyId and policy repo is empty`() = runTest(testDispatcher) {
        val childWithoutPolicy = Profile(id = 2, name = "Bob", description = "Age 8", enabled = true, policyId = null, createdAt = "", updatedAt = "")
        profileRepo.profilesFlow.value = listOf(childWithoutPolicy)
        policyRepo.policiesFlow.value = emptyList()

        val viewModel = createViewModel(2)
        testScheduler.advanceUntilIdle()

        viewModel.addDomainRule("youtube.com", true)
        testScheduler.advanceUntilIdle()

        assertTrue(policyRepo.createPolicyCalled)
        assertEquals(10, profileRepo.lastUpdatedPolicyId)
        assertEquals("youtube.com", policyRepo.lastAddedRuleTarget)
        assertFalse(viewModel.uiState.value.isSavingRule)
        assertFalse(viewModel.uiState.value.showAddDomainRuleDialog)
    }

    @Test
    fun `deleteRule deletes policy rule`() = runTest(testDispatcher) {
        val viewModel = createViewModel(1)
        testScheduler.advanceUntilIdle()

        viewModel.deleteRule(101)
        testScheduler.advanceUntilIdle()

        assertEquals(101, policyRepo.lastDeletedRuleId)
    }

    @Test
    fun `addSchedule creates downtime schedule for child`() = runTest(testDispatcher) {
        val viewModel = createViewModel(1)
        testScheduler.advanceUntilIdle()

        viewModel.addSchedule("Study Time", "17:00", "19:00", "1,2,3")
        testScheduler.advanceUntilIdle()

        assertEquals("Study Time", scheduleRepo.lastCreatedName)
    }

    @Test
    fun `addSchedule auto-creates policy and creates schedule when profile has null policyId and policy repo is empty`() = runTest(testDispatcher) {
        val childWithoutPolicy = Profile(id = 2, name = "Bob", description = "Age 8", enabled = true, policyId = null, createdAt = "", updatedAt = "")
        profileRepo.profilesFlow.value = listOf(childWithoutPolicy)
        policyRepo.policiesFlow.value = emptyList()

        val viewModel = createViewModel(2)
        testScheduler.advanceUntilIdle()

        viewModel.addSchedule("Bedtime", "21:00", "07:00", "0,1,2,3,4,5,6")
        testScheduler.advanceUntilIdle()

        assertTrue(policyRepo.createPolicyCalled)
        assertEquals(10, profileRepo.lastUpdatedPolicyId)
        assertEquals("Bedtime", scheduleRepo.lastCreatedName)
        assertFalse(viewModel.uiState.value.isSavingSchedule)
        assertFalse(viewModel.uiState.value.showAddScheduleDialog)
    }

    @Test
    fun `toggleSchedule toggles schedule state`() = runTest(testDispatcher) {
        val viewModel = createViewModel(1)
        testScheduler.advanceUntilIdle()

        viewModel.toggleSchedule(20, false)
        testScheduler.advanceUntilIdle()

        assertEquals(false, scheduleRepo.lastToggledEnabled)
    }

    @Test
    fun `deleteSchedule deletes schedule`() = runTest(testDispatcher) {
        val viewModel = createViewModel(1)
        testScheduler.advanceUntilIdle()

        viewModel.deleteSchedule(20)
        testScheduler.advanceUntilIdle()

        assertEquals(20, scheduleRepo.lastDeletedId)
    }

    @Test
    fun `openEditDialog and dismissEditDialog updates showEditDialog state`() = runTest(testDispatcher) {
        val viewModel = createViewModel(1)
        testScheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.showEditDialog)

        viewModel.openEditDialog()
        assertTrue(viewModel.uiState.value.showEditDialog)

        viewModel.dismissEditDialog()
        assertFalse(viewModel.uiState.value.showEditDialog)
    }

    @Test
    fun `openDeleteDialog and dismissDeleteDialog updates showDeleteDialog state`() = runTest(testDispatcher) {
        val viewModel = createViewModel(1)
        testScheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.showDeleteDialog)

        viewModel.openDeleteDialog()
        assertTrue(viewModel.uiState.value.showDeleteDialog)

        viewModel.dismissDeleteDialog()
        assertFalse(viewModel.uiState.value.showDeleteDialog)
    }

    @Test
    fun `confirmDelete triggers deleteProfileUseCase and emits NavigateBack event`() = runTest(testDispatcher) {
        val viewModel = createViewModel(1)
        testScheduler.advanceUntilIdle()

        viewModel.events.test {
            viewModel.confirmDelete()
            testScheduler.advanceUntilIdle()

            val event = awaitItem()
            assertTrue(event is ChildProfileEvent.NavigateBack)
        }

        assertFalse(viewModel.uiState.value.showDeleteDialog)
    }

    @Test
    fun `openAssignDevicesDialog and dismissAssignDevicesDialog toggles dialog and preselects assigned devices`() = runTest(testDispatcher) {
        val viewModel = createViewModel(1)
        testScheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.showAssignDevicesDialog)

        viewModel.openAssignDevicesDialog()
        assertTrue(viewModel.uiState.value.showAssignDevicesDialog)
        val device5 = viewModel.uiState.value.assignableDevices.find { it.id == 5 }
        assertNotNull(device5)
        assertTrue(device5!!.isSelected)

        viewModel.dismissAssignDevicesDialog()
        assertFalse(viewModel.uiState.value.showAssignDevicesDialog)
    }

    @Test
    fun `onToggleAssignableDevice toggles device selection state`() = runTest(testDispatcher) {
        val viewModel = createViewModel(1)
        testScheduler.advanceUntilIdle()

        viewModel.openAssignDevicesDialog()
        assertTrue(viewModel.uiState.value.assignableDevices.first { it.id == 5 }.isSelected)

        viewModel.onToggleAssignableDevice(5)
        assertFalse(viewModel.uiState.value.assignableDevices.first { it.id == 5 }.isSelected)

        viewModel.onToggleAssignableDevice(5)
        assertTrue(viewModel.uiState.value.assignableDevices.first { it.id == 5 }.isSelected)
    }

    @Test
    fun `onClearAllAssignableDevices deselects all devices`() = runTest(testDispatcher) {
        val viewModel = createViewModel(1)
        testScheduler.advanceUntilIdle()

        viewModel.openAssignDevicesDialog()
        viewModel.onClearAllAssignableDevices()

        assertTrue(viewModel.uiState.value.assignableDevices.all { !it.isSelected })
    }

    @Test
    fun `saveDeviceAssignments updates unassigned and assigned devices and emits success message`() = runTest(testDispatcher) {
        // Add a second unassigned device
        val unassignedDevice = Device(
            id = 6,
            name = "Kid Laptop",
            customName = null,
            brand = "Dell",
            model = "XPS",
            deviceCategory = "pc",
            confidenceScore = 1.0f,
            ipAddress = "192.168.1.51",
            networkIdentifier = "AA:BB:DD",
            profileId = null,
            overridePolicyId = null,
            enabled = true,
            lastSeen = "2026-10-29T10:00:00Z",
            createdAt = "2026-10-29T10:00:00Z",
            updatedAt = "2026-10-29T10:00:00Z"
        )
        deviceRepo.devicesFlow.value = deviceRepo.devicesFlow.value + unassignedDevice

        val viewModel = createViewModel(1)
        testScheduler.advanceUntilIdle()

        viewModel.openAssignDevicesDialog()
        // Unselect device 5 (currently assigned) and select device 6
        viewModel.onToggleAssignableDevice(5)
        viewModel.onToggleAssignableDevice(6)

        viewModel.events.test {
            viewModel.saveDeviceAssignments()
            testScheduler.advanceUntilIdle()

            val event = awaitItem()
            assertTrue(event is ChildProfileEvent.ShowMessage)
            assertEquals("Devices updated successfully", ((event as ChildProfileEvent.ShowMessage).message as? UiText.DynamicString)?.value)
        }

        assertFalse(viewModel.uiState.value.showAssignDevicesDialog)
        assertFalse(viewModel.uiState.value.isSyncingDevices)

        // Device 5 unassigned via sentinel (0 maps to no profile on the box), Device 6 assigned (profileId = 1)
        assertTrue(deviceRepo.updatedDevices.contains(5 to 0))
        assertTrue(deviceRepo.updatedDevices.contains(6 to 1))
    }

    @Test
    fun `saveDeviceAssignments emits failure message when updating device fails`() = runTest(testDispatcher) {
        val viewModel = createViewModel(1)
        testScheduler.advanceUntilIdle()

        viewModel.openAssignDevicesDialog()
        viewModel.onToggleAssignableDevice(5) // Unassign 5

        deviceRepo.shouldFailUpdate = true

        viewModel.events.test {
            viewModel.saveDeviceAssignments()
            testScheduler.advanceUntilIdle()

            val event = awaitItem()
            assertTrue(event is ChildProfileEvent.ShowMessage)
            assertEquals("Failed to update some device assignments", ((event as ChildProfileEvent.ShowMessage).message as? UiText.DynamicString)?.value)
        }

        assertFalse(viewModel.uiState.value.showAssignDevicesDialog)
    }

    @Test
    fun `toggleService adds service block rule when not blocked`() = runTest(testDispatcher) {
        val viewModel = createViewModel(1)
        testScheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isServiceBlocked("youtube"))

        viewModel.toggleService("youtube", true)
        testScheduler.advanceUntilIdle()

        assertEquals("youtube", policyRepo.lastAddedRuleTarget)
        assertTrue(viewModel.uiState.value.isServiceBlocked("youtube"))
        assertTrue(viewModel.uiState.value.blockedServices.contains("youtube"))
    }

    @Test
    fun `toggleService removes service block rule when already blocked`() = runTest(testDispatcher) {
        val viewModel = createViewModel(1)
        testScheduler.advanceUntilIdle()

        viewModel.toggleService("tiktok", true)
        testScheduler.advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isServiceBlocked("tiktok"))

        viewModel.toggleService("tiktok", false)
        testScheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isServiceBlocked("tiktok"))
        assertFalse(viewModel.uiState.value.blockedServices.contains("tiktok"))
    }

    @Test
    fun `grantBonusTime pauses schedule and emits ShowMessage event`() = runTest(testDispatcher) {
        val viewModel = createViewModel(1)
        testScheduler.advanceUntilIdle()

        viewModel.events.test {
            viewModel.grantBonusTime(scheduleId = 20, durationMinutes = 30)
            testScheduler.advanceUntilIdle()

            val event = awaitItem()
            assertTrue(event is ChildProfileEvent.ShowMessage)
            assertEquals("Allowed 30 min extra internet", ((event as ChildProfileEvent.ShowMessage).message as? UiText.DynamicString)?.value)
        }

        assertEquals(20, scheduleRepo.lastPausedId)
        assertEquals(30, scheduleRepo.lastPausedDuration)
    }

    @Test
    fun `resumeScheduleProtection resumes schedule and emits ShowMessage event`() = runTest(testDispatcher) {
        val viewModel = createViewModel(1)
        testScheduler.advanceUntilIdle()

        viewModel.events.test {
            viewModel.resumeScheduleProtection(scheduleId = 20)
            testScheduler.advanceUntilIdle()

            val event = awaitItem()
            assertTrue(event is ChildProfileEvent.ShowMessage)
            assertEquals("Schedule protection resumed", ((event as ChildProfileEvent.ShowMessage).message as? UiText.DynamicString)?.value)
        }

        assertEquals(20, scheduleRepo.lastResumedId)
    }

    @Test
    fun `openPairCompanionSheet sets showPairCompanionSheet to true`() = runTest(testDispatcher) {
        val viewModel = createViewModel(1)
        testScheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.showPairCompanionSheet)
        viewModel.openPairCompanionSheet()
        assertTrue(viewModel.uiState.value.showPairCompanionSheet)
    }

    @Test
    fun `dismissPairCompanionSheet sets showPairCompanionSheet to false`() = runTest(testDispatcher) {
        val viewModel = createViewModel(1)
        testScheduler.advanceUntilIdle()

        viewModel.openPairCompanionSheet()
        assertTrue(viewModel.uiState.value.showPairCompanionSheet)

        viewModel.dismissPairCompanionSheet()
        assertFalse(viewModel.uiState.value.showPairCompanionSheet)
    }

    @Test
    fun `3-step pairing session lifecycle updates state correctly`() = runTest(testDispatcher) {
        val viewModel = createViewModel(1)
        testScheduler.advanceUntilIdle()

        // 1. Open sheet -> starts at CREATE_PIN
        viewModel.openPairCompanionSheet()
        assertEquals(CompanionPairingStep.CREATE_PIN, viewModel.uiState.value.pairCompanionStep)
        assertFalse(viewModel.uiState.value.isPairingActive)

        // 2. Parent sets 4-digit code and starts session -> WAITING_FOR_CHILD
        viewModel.startPairingSession("4821")
        assertEquals("4821", viewModel.uiState.value.pairCompanionPin)
        assertEquals(CompanionPairingStep.WAITING_FOR_CHILD, viewModel.uiState.value.pairCompanionStep)
        assertTrue(viewModel.uiState.value.isPairingActive)

        // 3. Child enters code -> PAIRED_SUCCESS
        viewModel.onCompanionPairedSuccess()
        assertEquals(CompanionPairingStep.PAIRED_SUCCESS, viewModel.uiState.value.pairCompanionStep)
        assertFalse(viewModel.uiState.value.isPairingActive)

        // 4. Dismiss sheet closes it
        viewModel.dismissPairCompanionSheet()
        assertFalse(viewModel.uiState.value.showPairCompanionSheet)
    }

    @Test
    fun `openPairCompanionSheet with existing PIN skips CREATE_PIN and starts at WAITING_FOR_CHILD`() = runTest(testDispatcher) {
        val viewModel = createViewModel(1)
        testScheduler.advanceUntilIdle()

        // Establish PIN and complete initial pairing
        viewModel.openPairCompanionSheet()
        assertEquals(CompanionPairingStep.CREATE_PIN, viewModel.uiState.value.pairCompanionStep)
        viewModel.startPairingSession("9988")
        viewModel.onCompanionPairedSuccess()
        viewModel.finishPairingAndDismiss()
        assertTrue(viewModel.uiState.value.isCompanionPaired)

        // Linking another device for the same child profile
        viewModel.openPairCompanionSheet()
        // Should skip CREATE_PIN and start directly at WAITING_FOR_CHILD with existing PIN!
        assertEquals("9988", viewModel.uiState.value.pairCompanionPin)
        assertEquals(CompanionPairingStep.WAITING_FOR_CHILD, viewModel.uiState.value.pairCompanionStep)
        assertTrue(viewModel.uiState.value.isPairingActive)

        // Parent can optionally edit/change PIN
        viewModel.editPairingPin()
        assertEquals(CompanionPairingStep.CREATE_PIN, viewModel.uiState.value.pairCompanionStep)
        assertFalse(viewModel.uiState.value.isPairingActive)
    }

    @Test
    fun `cancelPairingSession dismisses sheet cleanly without hanging`() = runTest(testDispatcher) {
        val viewModel = createViewModel(1)
        testScheduler.advanceUntilIdle()

        viewModel.openPairCompanionSheet()
        assertTrue(viewModel.uiState.value.showPairCompanionSheet)
        viewModel.updateCompanionPin("12")
        viewModel.cancelPairingSession()
        assertFalse(viewModel.uiState.value.isPairingActive)
        assertFalse(viewModel.uiState.value.showPairCompanionSheet)
    }

    @Test
    fun `companion pairing persists across ViewModel instances using CompanionPairingRepository`() = runTest(testDispatcher) {
        val viewModel1 = createViewModel(1)
        testScheduler.advanceUntilIdle()

        viewModel1.openPairCompanionSheet()
        viewModel1.startPairingSession("4821")
        viewModel1.onCompanionPairedSuccess()
        viewModel1.finishPairingAndDismiss()
        assertTrue(viewModel1.uiState.value.isCompanionPaired)

        // Simulate app restart / ViewModel recreation with new instance using same persistent repository
        val viewModel2 = createViewModel(1)
        testScheduler.advanceUntilIdle()
        assertTrue(viewModel2.uiState.value.isCompanionPaired)
        assertEquals("4821", viewModel2.uiState.value.pairCompanionPin)
    }

    @Test
    fun `onCompanionPinChangedFromChild updates pairing pin and persists it`() = runTest(testDispatcher) {
        val viewModel = createViewModel(1)
        testScheduler.advanceUntilIdle()

        viewModel.onCompanionPinChangedFromChild("7788")
        assertEquals("7788", viewModel.uiState.value.pairCompanionPin)
        assertEquals("7788", companionPairingRepo.getCompanionPin(1))
    }

    @Test
    fun `finishPairingAndDismiss marks isCompanionPaired to true and closes sheet`() = runTest(testDispatcher) {
        val viewModel = createViewModel(1)
        testScheduler.advanceUntilIdle()

        viewModel.openPairCompanionSheet()
        viewModel.startPairingSession("4821")
        viewModel.onCompanionPairedSuccess()
        assertTrue(viewModel.uiState.value.isCompanionPaired)

        viewModel.finishPairingAndDismiss()
        assertFalse(viewModel.uiState.value.showPairCompanionSheet)
        assertTrue(viewModel.uiState.value.isCompanionPaired)
    }

    @Test
    fun `unpairCompanionDevice sets isCompanionPaired to false and dismisses dialog`() = runTest(testDispatcher) {
        val viewModel = createViewModel(1)
        testScheduler.advanceUntilIdle()

        viewModel.finishPairingAndDismiss()
        assertTrue(viewModel.uiState.value.isCompanionPaired)

        viewModel.openManageCompanionSheet()
        assertTrue(viewModel.uiState.value.showManageCompanionSheet)

        viewModel.openUnpairCompanionDialog()
        assertTrue(viewModel.uiState.value.showUnpairCompanionDialog)

        viewModel.unpairCompanionDevice()
        assertFalse(viewModel.uiState.value.isCompanionPaired)
        assertFalse(viewModel.uiState.value.showManageCompanionSheet)
        assertFalse(viewModel.uiState.value.showUnpairCompanionDialog)
    }

    @Test
    fun `configured box is reachable so child controls are not blocked`() = runTest(testDispatcher) {
        val viewModel = createViewModel(1)
        testScheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isBoxConfigured)
        assertTrue(viewModel.uiState.value.isBoxReachable)
    }

    @Test
    fun `initProfileId initializes pairing state and receives updates reactively`() = runTest(testDispatcher) {
        companionPairingRepo.setCompanionPaired(2, true)
        companionPairingRepo.setCompanionPin(2, "9999")

        // Start viewModel with 0 (unbound initially, as in dynamic composable)
        val viewModel = createViewModel(0)
        testScheduler.advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isCompanionPaired)

        // Bind profile 2
        viewModel.initProfileId(2)
        testScheduler.advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isCompanionPaired)
        assertEquals("9999", viewModel.uiState.value.pairCompanionPin)

        // Now change PIN externally via repository (simulating background sync)
        companionPairingRepo.setCompanionPin(2, "1111")
        testScheduler.advanceUntilIdle()
        assertEquals("1111", viewModel.uiState.value.pairCompanionPin)
    }
}
