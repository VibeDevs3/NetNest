package com.vibedevs3.netnest.feature.policies

import app.cash.turbine.test
import com.vibedevs3.netnest.core.ui.text.UiText
import com.vibedevs3.netnest.domain.auth.repository.AppSettingsRepository
import com.vibedevs3.netnest.domain.device.model.Device
import com.vibedevs3.netnest.domain.device.repository.DeviceRepository
import com.vibedevs3.netnest.domain.device.usecase.ObserveDevicesUseCase
import com.vibedevs3.netnest.domain.policy.model.Policy
import com.vibedevs3.netnest.domain.policy.model.PolicyRule
import com.vibedevs3.netnest.domain.policy.repository.PolicyRepository
import com.vibedevs3.netnest.domain.policy.usecase.AddPolicyRuleUseCase
import com.vibedevs3.netnest.domain.policy.usecase.CreatePolicyUseCase
import com.vibedevs3.netnest.domain.policy.usecase.DeletePolicyRuleUseCase
import com.vibedevs3.netnest.domain.policy.usecase.ObservePoliciesUseCase
import com.vibedevs3.netnest.domain.policy.usecase.SyncPoliciesUseCase
import com.vibedevs3.netnest.domain.policy.usecase.UpdatePolicyUseCase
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
class PoliciesViewModelTest {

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

    private class FakePolicyRepository : PolicyRepository {
        val policiesFlow = MutableStateFlow<List<Policy>>(emptyList())
        var syncResultToReturn: Result<Unit> = Result.success(Unit)
        var updateResultToReturn: Result<Policy>? = null
        var addRuleResultToReturn: Result<PolicyRule>? = null
        var deleteRuleResultToReturn: Result<Unit> = Result.success(Unit)

        var lastUpdatedSafeSearch: Boolean? = null
        var lastUpdatedSafeBrowsing: Boolean? = null
        var lastUpdatedParentalControl: Boolean? = null

        var lastAddedRulePolicyId: Int? = null
        var lastAddedRuleType: String? = null
        var lastAddedRuleTarget: String? = null
        var lastAddedRuleAction: String? = null
        var lastDeletedRuleId: Int? = null

        override fun observePolicies(): Flow<List<Policy>> = policiesFlow

        override fun observePolicy(id: Int): Flow<Policy?> =
            policiesFlow.map { list -> list.find { it.id == id } }

        override suspend fun syncPolicies(): Result<Unit> = syncResultToReturn

        override suspend fun createPolicy(
            name: String,
            safeSearch: Boolean,
            safeBrowsing: Boolean,
            parentalControl: Boolean,
            rules: List<PolicyRule>
        ): Result<Policy> {
            val created = Policy(
                id = 1,
                name = name,
                safeSearchEnabled = safeSearch,
                safeBrowsingEnabled = safeBrowsing,
                parentalControlEnabled = parentalControl,
                enabled = true,
                rules = rules
            )
            policiesFlow.value = listOf(created)
            return Result.success(created)
        }

        override suspend fun updatePolicy(
            id: Int,
            name: String?,
            safeSearch: Boolean?,
            safeBrowsing: Boolean?,
            parentalControl: Boolean?,
            enabled: Boolean?
        ): Result<Policy> {
            lastUpdatedSafeSearch = safeSearch
            lastUpdatedSafeBrowsing = safeBrowsing
            lastUpdatedParentalControl = parentalControl

            return updateResultToReturn ?: run {
                val current = policiesFlow.value.find { it.id == id }
                    ?: Policy(id, "Test", true, true, true, true)
                val updated = current.copy(
                    safeSearchEnabled = safeSearch ?: current.safeSearchEnabled,
                    safeBrowsingEnabled = safeBrowsing ?: current.safeBrowsingEnabled,
                    parentalControlEnabled = parentalControl ?: current.parentalControlEnabled,
                    enabled = enabled ?: current.enabled
                )
                policiesFlow.value = policiesFlow.value.map { if (it.id == id) updated else it }
                Result.success(updated)
            }
        }

        override suspend fun deletePolicy(id: Int): Result<Unit> {
            policiesFlow.value = policiesFlow.value.filter { it.id != id }
            return Result.success(Unit)
        }

        override suspend fun addRule(
            policyId: Int,
            type: String,
            target: String,
            action: String
        ): Result<PolicyRule> {
            lastAddedRulePolicyId = policyId
            lastAddedRuleType = type
            lastAddedRuleTarget = target
            lastAddedRuleAction = action

            return addRuleResultToReturn ?: run {
                val rule = PolicyRule(
                    id = 100,
                    policyId = policyId,
                    type = type,
                    target = target,
                    action = action,
                    enabled = true
                )
                val current = policiesFlow.value.find { it.id == policyId }
                if (current != null) {
                    val updated = current.copy(rules = current.rules + rule)
                    policiesFlow.value = policiesFlow.value.map { if (it.id == policyId) updated else it }
                }
                Result.success(rule)
            }
        }

        override suspend fun deleteRule(ruleId: Int): Result<Unit> {
            lastDeletedRuleId = ruleId
            return deleteRuleResultToReturn.also {
                if (it.isSuccess) {
                    policiesFlow.value = policiesFlow.value.map { p ->
                        p.copy(rules = p.rules.filter { r -> r.id != ruleId })
                    }
                }
            }
        }
    }

    private class FakeProfileRepository : ProfileRepository {
        val profilesFlow = MutableStateFlow<List<Profile>>(emptyList())

        override fun observeProfiles(): Flow<List<Profile>> = profilesFlow

        override fun observeProfile(id: Int): Flow<Profile?> =
            profilesFlow.map { list -> list.find { it.id == id } }

        override suspend fun syncProfiles(): Result<Unit> = Result.success(Unit)

        override suspend fun createProfile(
            name: String,
            description: String?,
            enabled: Boolean,
            policyId: Int?
        ): Result<Profile> = TODO()

        override suspend fun updateProfile(
            id: Int,
            name: String?,
            description: String?,
            enabled: Boolean?,
            policyId: Int?
        ): Result<Profile> = TODO()

        override suspend fun deleteProfile(id: Int): Result<Unit> = Result.success(Unit)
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
        ): Result<Device> = TODO()

        override suspend fun deleteDevice(id: Int): Result<Unit> = Result.success(Unit)
    }

    private lateinit var appSettingsRepository: FakeAppSettingsRepository
    private lateinit var policyRepository: FakePolicyRepository
    private lateinit var profileRepository: FakeProfileRepository
    private lateinit var deviceRepository: FakeDeviceRepository
    private lateinit var viewModel: PoliciesViewModel

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        appSettingsRepository = FakeAppSettingsRepository()
        policyRepository = FakePolicyRepository()
        profileRepository = FakeProfileRepository()
        deviceRepository = FakeDeviceRepository()
        viewModel = PoliciesViewModel(
            observePoliciesUseCase = ObservePoliciesUseCase(policyRepository),
            observeProfilesUseCase = ObserveProfilesUseCase(profileRepository),
            observeDevicesUseCase = ObserveDevicesUseCase(deviceRepository),
            syncPoliciesUseCase = SyncPoliciesUseCase(policyRepository),
            createPolicyUseCase = CreatePolicyUseCase(policyRepository),
            updatePolicyUseCase = UpdatePolicyUseCase(policyRepository),
            addPolicyRuleUseCase = AddPolicyRuleUseCase(policyRepository),
            deletePolicyRuleUseCase = DeletePolicyRuleUseCase(policyRepository),
            appSettingsRepository = appSettingsRepository
        )
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state when unconnected has isBoxConnected false and empty policies`() = runTest {
        val state = viewModel.uiState.value
        assertFalse(state.isBoxConnected)
        assertTrue(state.policies.isEmpty())
        assertNull(state.selectedPolicy)
    }

    @Test
    fun `when box is connected observes url and updates state`() = runTest {
        appSettingsRepository.storedUrl.value = "http://192.168.0.171:8000"
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isBoxConnected)
    }

    @Test
    fun `when policies emitted maps to UI model and selects master policy`() = runTest {
        val policy = Policy(
            id = 1,
            name = "Home Shield",
            safeSearchEnabled = true,
            safeBrowsingEnabled = true,
            parentalControlEnabled = false,
            enabled = true,
            rules = listOf(
                PolicyRule(10, 1, "domain", "tiktok.com", "block", true),
                PolicyRule(11, 1, "category", "adult", "block", true)
            )
        )
        policyRepository.policiesFlow.value = listOf(policy)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(1, state.policies.size)
        assertEquals("Home Shield", state.selectedPolicy?.name)
        assertTrue(state.selectedPolicy?.safeSearchEnabled == true)
        assertFalse(state.selectedPolicy?.parentalControlEnabled == true)
        assertTrue(state.isCategoryBlocked("adult"))
        assertEquals(1, state.customRules.size)
        assertEquals("tiktok.com", state.customRules.first().target)
    }

    @Test
    fun `toggleSafeSearch updates policy and sends show message event`() = runTest {
        val policy = Policy(1, "Home Shield", safeSearchEnabled = false, true, true, true)
        policyRepository.policiesFlow.value = listOf(policy)
        advanceUntilIdle()

        viewModel.events.test {
            viewModel.toggleSafeSearch(true)
            advanceUntilIdle()

            assertEquals(true, policyRepository.lastUpdatedSafeSearch)
            val event = awaitItem()
            assertTrue(event is PoliciesEvent.ShowMessage)
        }
    }

    @Test
    fun `toggleCategory adds category rule when blocking`() = runTest {
        val policy = Policy(1, "Home Shield", true, true, true, true, rules = emptyList())
        policyRepository.policiesFlow.value = listOf(policy)
        advanceUntilIdle()

        viewModel.toggleCategory("gambling", shouldBlock = true)
        advanceUntilIdle()

        assertEquals(1, policyRepository.lastAddedRulePolicyId)
        assertEquals("CATEGORY", policyRepository.lastAddedRuleType)
        assertEquals("gambling", policyRepository.lastAddedRuleTarget)
        assertEquals("BLOCK", policyRepository.lastAddedRuleAction)
        assertTrue(viewModel.uiState.value.isCategoryBlocked("gambling"))
    }

    @Test
    fun `toggleCategory deletes category rule when unblocking`() = runTest {
        val rule = PolicyRule(42, 1, "category", "adult", "block", true)
        val policy = Policy(1, "Home Shield", true, true, true, true, rules = listOf(rule))
        policyRepository.policiesFlow.value = listOf(policy)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isCategoryBlocked("adult"))

        viewModel.toggleCategory("adult", shouldBlock = false)
        advanceUntilIdle()

        assertEquals(42, policyRepository.lastDeletedRuleId)
        assertFalse(viewModel.uiState.value.isCategoryBlocked("adult"))
    }

    @Test
    fun `submitAddRule with invalid domain sets error and does not call repository`() = runTest {
        val policy = Policy(1, "Home Shield", true, true, true, true)
        policyRepository.policiesFlow.value = listOf(policy)
        advanceUntilIdle()

        viewModel.openAddRuleDialog()
        viewModel.onAddRuleTargetChange("not a valid domain")
        viewModel.submitAddRule()
        advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.addRuleTargetError)
        assertNull(policyRepository.lastAddedRuleTarget)
    }

    @Test
    fun `submitAddRule with valid domain cleans prefix and adds rule`() = runTest {
        val policy = Policy(1, "Home Shield", true, true, true, true)
        policyRepository.policiesFlow.value = listOf(policy)
        advanceUntilIdle()

        viewModel.openAddRuleDialog()
        viewModel.onAddRuleTargetChange("https://youtube.com/")
        viewModel.onAddRuleActionChange("block")

        viewModel.events.test {
            viewModel.submitAddRule()
            advanceUntilIdle()

            assertEquals("youtube.com", policyRepository.lastAddedRuleTarget)
            assertEquals("BLOCK", policyRepository.lastAddedRuleAction)
            assertFalse(viewModel.uiState.value.isAddingRule)

            val event = awaitItem()
            assertTrue(event is PoliciesEvent.ShowMessage)
        }
    }

    @Test
    fun `executeDeleteRule removes rule and emits event`() = runTest {
        val rule = PolicyRule(99, 1, "domain", "gambling.com", "block", true)
        val policy = Policy(1, "Home Shield", true, true, true, true, rules = listOf(rule))
        policyRepository.policiesFlow.value = listOf(policy)
        advanceUntilIdle()

        viewModel.requestDeleteRule(rule.toUiModel())
        assertEquals(99, viewModel.uiState.value.ruleToDelete?.id)

        viewModel.events.test {
            viewModel.executeDeleteRule()
            advanceUntilIdle()

            assertEquals(99, policyRepository.lastDeletedRuleId)
            assertNull(viewModel.uiState.value.ruleToDelete)
            val event = awaitItem()
            assertTrue(event is PoliciesEvent.ShowMessage)
        }
    }

    @Test
    fun `refreshPolicies error updates error message`() = runTest {
        policyRepository.syncResultToReturn = Result.failure(IOException("Server error"))

        viewModel.refreshPolicies(isPullToRefresh = false)
        advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.errorMessage)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `policyScope calculates assigned children and device overrides correctly`() = runTest {
        val policy = Policy(id = 1, name = "Kids Safety", safeSearchEnabled = true, safeBrowsingEnabled = true, parentalControlEnabled = true, enabled = true)
        val childProfile = Profile(id = 10, name = "Aaliyah", description = null, enabled = true, policyId = 1, createdAt = "", updatedAt = "")
        val overrideDevice = Device(
            id = 101,
            name = "iPad Pro",
            customName = "Aaliyah's iPad",
            ipAddress = "192.168.0.50",
            networkIdentifier = "AA:BB:CC:DD:EE:FF",
            profileId = 10,
            overridePolicyId = 1,
            enabled = true,
            lastSeen = null,
            createdAt = "",
            updatedAt = ""
        )

        policyRepository.policiesFlow.value = listOf(policy)
        profileRepository.profilesFlow.value = listOf(childProfile)
        deviceRepository.devicesFlow.value = listOf(overrideDevice)
        advanceUntilIdle()

        val scope = viewModel.uiState.value.policyScope
        assertTrue(scope.isDefaultPolicy)
        assertEquals(listOf("Aaliyah"), scope.assignedProfileNames)
        assertEquals(listOf("Aaliyah's iPad"), scope.overrideDeviceNames)
    }
}
