package com.vibedevs3.netnest.feature.dashboard.viewmodel

import com.vibedevs3.netnest.domain.auth.exception.BoxUnreachableException
import com.vibedevs3.netnest.domain.auth.exception.InvalidCredentialsException
import com.vibedevs3.netnest.domain.auth.exception.RateLimitedException
import com.vibedevs3.netnest.domain.auth.model.CloudUser
import com.vibedevs3.netnest.domain.auth.model.LocalAdminCredentials
import com.vibedevs3.netnest.domain.auth.model.LocalAdminSessionStatus
import com.vibedevs3.netnest.domain.auth.model.LocalAdminUser
import com.vibedevs3.netnest.domain.auth.model.UserProfile
import com.vibedevs3.netnest.domain.auth.repository.AppSettingsRepository
import com.vibedevs3.netnest.domain.auth.repository.AuthRepository
import com.vibedevs3.netnest.domain.auth.repository.CloudAuthRepository
import com.vibedevs3.netnest.domain.auth.repository.UserProfileRepository
import com.vibedevs3.netnest.domain.auth.usecase.GetLocalAdminSessionUseCase
import com.vibedevs3.netnest.domain.auth.usecase.GetUserProfileUseCase
import com.vibedevs3.netnest.domain.auth.usecase.LoginLocalAdminUseCase
import com.vibedevs3.netnest.domain.auth.usecase.SyncUserProfileUseCase
import com.vibedevs3.netnest.domain.device.model.Device
import com.vibedevs3.netnest.domain.device.repository.DeviceRepository
import com.vibedevs3.netnest.domain.device.usecase.ObserveDevicesUseCase
import com.vibedevs3.netnest.domain.device.usecase.SyncDevicesUseCase
import com.vibedevs3.netnest.domain.device.usecase.UpdateDeviceUseCase
import com.vibedevs3.netnest.domain.health.model.BoxHealth
import com.vibedevs3.netnest.domain.health.model.BoxSystemInfo
import com.vibedevs3.netnest.domain.health.model.FilteringState
import com.vibedevs3.netnest.domain.health.repository.HealthRepository
import com.vibedevs3.netnest.domain.health.usecase.GetFilteringStateUseCase
import com.vibedevs3.netnest.domain.health.usecase.GetSystemInfoUseCase
import com.vibedevs3.netnest.domain.health.usecase.PauseFilteringUseCase
import com.vibedevs3.netnest.domain.health.usecase.ProbeBoxHealthUseCase
import com.vibedevs3.netnest.domain.health.usecase.ResumeFilteringUseCase
import com.vibedevs3.netnest.domain.health.usecase.SetFilteringStatusUseCase
import com.vibedevs3.netnest.domain.policy.model.Policy
import com.vibedevs3.netnest.domain.policy.model.PolicyRule
import com.vibedevs3.netnest.domain.policy.repository.PolicyRepository
import com.vibedevs3.netnest.domain.policy.usecase.AddPolicyRuleUseCase
import com.vibedevs3.netnest.domain.policy.usecase.DeletePolicyRuleUseCase
import com.vibedevs3.netnest.domain.policy.usecase.ObservePoliciesUseCase
import com.vibedevs3.netnest.domain.policy.usecase.SyncPoliciesUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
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

@OptIn(ExperimentalCoroutinesApi::class)
class LiteDashboardViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var fakeAuthRepo: FakeCloudAuthRepo
    private lateinit var fakeAppSettingsRepo: FakeAppSettingsRepo
    private lateinit var fakeLocalAuthRepo: FakeLocalAuthRepo
    private lateinit var fakeProfileRepo: FakeUserProfileRepository
    private lateinit var fakeHealthRepo: FakeHealthRepo
    private lateinit var fakePolicyRepo: FakePolicyRepo
    private lateinit var fakeDeviceRepo: FakeDeviceRepo
    private lateinit var viewModel: LiteDashboardViewModel

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeAuthRepo = FakeCloudAuthRepo()
        fakeAppSettingsRepo = FakeAppSettingsRepo()
        fakeLocalAuthRepo = FakeLocalAuthRepo()
        fakeProfileRepo = FakeUserProfileRepository()
        fakeProfileRepo.profiles["user1"] = UserProfile(
            id = "user1",
            email = "parent@example.com",
            displayName = "Parent Admin",
            avatarUrl = null,
            role = "guardian"
        )
        fakeHealthRepo = FakeHealthRepo()
        fakePolicyRepo = FakePolicyRepo()
        fakeDeviceRepo = FakeDeviceRepo()

        viewModel = createViewModel()
    }

    private fun createViewModel(): LiteDashboardViewModel {
        return LiteDashboardViewModel(
            cloudAuthRepository = fakeAuthRepo,
            appSettingsRepository = fakeAppSettingsRepo,
            probeBoxHealthUseCase = ProbeBoxHealthUseCase(fakeHealthRepo),
            getUserProfileUseCase = GetUserProfileUseCase(fakeProfileRepo),
            syncUserProfileUseCase = SyncUserProfileUseCase(fakeProfileRepo),
            setFilteringStatusUseCase = SetFilteringStatusUseCase(fakeHealthRepo),
            getFilteringStateUseCase = GetFilteringStateUseCase(fakeHealthRepo),
            getSystemInfoUseCase = GetSystemInfoUseCase(fakeHealthRepo),
            pauseFilteringUseCase = PauseFilteringUseCase(fakeHealthRepo),
            resumeFilteringUseCase = ResumeFilteringUseCase(fakeHealthRepo),
            observePoliciesUseCase = ObservePoliciesUseCase(fakePolicyRepo),
            syncPoliciesUseCase = SyncPoliciesUseCase(fakePolicyRepo),
            addPolicyRuleUseCase = AddPolicyRuleUseCase(fakePolicyRepo),
            deletePolicyRuleUseCase = DeletePolicyRuleUseCase(fakePolicyRepo),
            observeDevicesUseCase = ObserveDevicesUseCase(fakeDeviceRepo),
            syncDevicesUseCase = SyncDevicesUseCase(fakeDeviceRepo),
            updateDeviceUseCase = UpdateDeviceUseCase(fakeDeviceRepo),
            getLocalAdminSessionUseCase = GetLocalAdminSessionUseCase(fakeLocalAuthRepo),
            loginLocalAdminUseCase = LoginLocalAdminUseCase(fakeLocalAuthRepo)
        )
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initialization loads user, domains, devices, and filtering state when box is configured and reachable`() = runTest {
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("Parent Admin", state.user?.displayName)
        assertEquals("guardian", state.user?.role)
        assertEquals("NetNest Lite", state.boxTitle)
        assertEquals("ESP32-WROOM-32", state.boxModel)
        assertTrue(state.isBoxConfigured)
        assertTrue(state.isBoxReachable)
        assertTrue(state.isFilteringEnabled)
        assertEquals(2, state.blockedDomains.size)
        assertEquals("reddit.com", state.blockedDomains[0].domain)
        assertEquals(2, state.devices.size)
        assertEquals(1, state.activeDeviceCount)
        assertEquals(1, state.offlineDeviceCount)
    }

    @Test
    fun `initialization with no configured box url sets isBoxConfigured to false and isBoxReachable to false`() = runTest {
        fakeAppSettingsRepo.emitBoxBaseUrl(null)
        viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isBoxConfigured)
        assertFalse(state.isBoxReachable)
        assertNull(state.configuredBoxUrl)
    }

    @Test
    fun `box reachability failure marks isBoxReachable as false`() = runTest {
        fakeHealthRepo.shouldProbeFail = true
        fakeAppSettingsRepo.emitBoxBaseUrl("http://192.168.0.120")
        viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.isBoxConfigured)
        assertFalse(state.isBoxReachable)
    }

    @Test
    fun `retryBoxConnection triggers reachability check and succeeds when healthy`() = runTest {
        fakeHealthRepo.shouldProbeFail = true
        fakeAppSettingsRepo.emitBoxBaseUrl("http://192.168.0.120")
        viewModel = createViewModel()
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isBoxReachable)

        fakeHealthRepo.shouldProbeFail = false
        viewModel.retryBoxConnection()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isBoxReachable)
    }

    @Test
    fun `observeBoxSessionExpiration triggers isBoxSessionExpired and shows reauth sheet`() = runTest {
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isBoxSessionExpired)
        assertFalse(viewModel.uiState.value.showReauthPasscodeSheet)

        fakeLocalAuthRepo.expiredEvents.tryEmit(Unit)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isBoxSessionExpired)
        assertTrue(viewModel.uiState.value.showReauthPasscodeSheet)
        assertNull(viewModel.uiState.value.reauthError)
    }

    @Test
    fun `reauthenticateBox success clears isBoxSessionExpired and dismisses sheet`() = runTest {
        advanceUntilIdle()
        fakeLocalAuthRepo.expiredEvents.tryEmit(Unit)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isBoxSessionExpired)

        viewModel.reauthenticateBox("123456")
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isBoxSessionExpired)
        assertFalse(viewModel.uiState.value.showReauthPasscodeSheet)
        assertNull(viewModel.uiState.value.reauthError)
        assertEquals("Re-authenticated with NetNest Box successfully", viewModel.uiState.value.userMessage)
    }

    @Test
    fun `reauthenticateBox invalid credentials sets error message`() = runTest {
        fakeLocalAuthRepo.shouldLoginFail = true
        fakeLocalAuthRepo.loginFailureException = InvalidCredentialsException()
        advanceUntilIdle()
        fakeLocalAuthRepo.expiredEvents.tryEmit(Unit)
        advanceUntilIdle()

        viewModel.reauthenticateBox("wrong_passcode")
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isBoxSessionExpired)
        assertTrue(viewModel.uiState.value.showReauthPasscodeSheet)
        assertEquals("Incorrect passcode", viewModel.uiState.value.reauthError)
    }

    @Test
    fun `reauthenticateBox rate limit sets wait 5 minutes message`() = runTest {
        fakeLocalAuthRepo.shouldLoginFail = true
        fakeLocalAuthRepo.loginFailureException = RateLimitedException()
        advanceUntilIdle()
        fakeLocalAuthRepo.expiredEvents.tryEmit(Unit)
        advanceUntilIdle()

        viewModel.reauthenticateBox("wrong_passcode")
        advanceUntilIdle()

        assertEquals("Too many failed attempts. Please wait 5 minutes.", viewModel.uiState.value.reauthError)
    }

    @Test
    fun `dismissReauthPasscodeSheet hides sheet while keeping expired flag true`() = runTest {
        advanceUntilIdle()
        fakeLocalAuthRepo.expiredEvents.tryEmit(Unit)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.showReauthPasscodeSheet)

        viewModel.dismissReauthPasscodeSheet()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.showReauthPasscodeSheet)
        assertTrue(viewModel.uiState.value.isBoxSessionExpired)
    }

    @Test
    fun `toggleGlobalFiltering toggles health filtering status`() = runTest {
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isFilteringEnabled)

        viewModel.toggleGlobalFiltering(false)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isFilteringEnabled)
        assertFalse(fakeHealthRepo.filteringEnabled)

        viewModel.toggleGlobalFiltering(true)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isFilteringEnabled)
        assertTrue(fakeHealthRepo.filteringEnabled)
    }

    @Test
    fun `pauseProtection pauses filtering and sets pausedUntil`() = runTest {
        advanceUntilIdle()

        viewModel.pauseProtection(15)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isFilteringEnabled)
        assertEquals("2026-11-16T12:00:00Z", viewModel.uiState.value.filteringPausedUntil)
    }

    @Test
    fun `resumeProtection restores filtering and clears pausedUntil`() = runTest {
        advanceUntilIdle()
        viewModel.pauseProtection(30)
        advanceUntilIdle()

        viewModel.resumeProtection()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isFilteringEnabled)
        assertNull(viewModel.uiState.value.filteringPausedUntil)
    }

    @Test
    fun `addBlockedDomain normalizes domain and saves rule`() = runTest {
        advanceUntilIdle()

        viewModel.openAddDomainDialog()
        assertTrue(viewModel.uiState.value.isAddingDomain)

        viewModel.updateNewDomainInput("  HTTPS://roblox.com/games  ")
        viewModel.addBlockedDomain()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isAddingDomain)
        assertEquals(3, viewModel.uiState.value.blockedDomains.size)
        assertTrue(viewModel.uiState.value.blockedDomains.any { it.domain == "roblox.com" })
    }

    @Test
    fun `addBlockedDomain fails on invalid or duplicate domain`() = runTest {
        advanceUntilIdle()

        viewModel.openAddDomainDialog()
        viewModel.updateNewDomainInput("nodots")
        viewModel.addBlockedDomain()

        assertNotNull(viewModel.uiState.value.domainActionError)

        viewModel.updateNewDomainInput("reddit.com")
        viewModel.addBlockedDomain()

        assertEquals("Domain is already blocked", viewModel.uiState.value.domainActionError)
    }

    @Test
    fun `addBlockedDomain rejects domains covered by built-in protection`() = runTest {
        advanceUntilIdle()

        viewModel.openAddDomainDialog()
        viewModel.updateNewDomainInput("m.youtube.com")
        viewModel.addBlockedDomain()

        assertEquals(
            "This domain is already covered by built-in protection",
            viewModel.uiState.value.domainActionError
        )
        assertFalse(viewModel.uiState.value.isSavingDomain)
        assertEquals(2, fakePolicyRepo.rules.size)
    }

    @Test
    fun `deleteBlockedDomain removes domain from rule list`() = runTest {
        advanceUntilIdle()
        assertEquals(2, viewModel.uiState.value.blockedDomains.size)

        viewModel.deleteBlockedDomain(101)
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.blockedDomains.size)
        assertFalse(viewModel.uiState.value.blockedDomains.any { it.id == 101 })
    }

    @Test
    fun `toggleDeviceProtection updates device protection status`() = runTest {
        advanceUntilIdle()

        viewModel.toggleDeviceProtection("1", enableProtection = false)
        advanceUntilIdle()

        val updated = fakeDeviceRepo.devicesFlow.value.first { it.id == 1 }
        assertFalse(updated.enabled)
    }

    @Test
    fun `confirmRenameDevice updates custom name`() = runTest {
        advanceUntilIdle()
        val device = viewModel.uiState.value.devices.first()

        viewModel.openRenameDialog(device)
        viewModel.updateRenameInput("Kid's iPad Pro")
        viewModel.confirmRenameDevice()
        advanceUntilIdle()

        val updated = fakeDeviceRepo.devicesFlow.value.first { it.id == 1 }
        assertEquals("Kid's iPad Pro", updated.customName)
    }

    @Test
    fun `device filtering returns correct subsets`() = runTest {
        advanceUntilIdle()

        viewModel.setDeviceFilter(LiteDeviceFilter.ALL)
        assertEquals(2, viewModel.uiState.value.filteredDevices.size)

        viewModel.setDeviceFilter(LiteDeviceFilter.ACTIVE)
        assertEquals(1, viewModel.uiState.value.filteredDevices.size)
        assertEquals("1", viewModel.uiState.value.filteredDevices[0].id)

        viewModel.setDeviceFilter(LiteDeviceFilter.OFFLINE)
        assertEquals(1, viewModel.uiState.value.filteredDevices.size)
        assertEquals("2", viewModel.uiState.value.filteredDevices[0].id)
    }

    // --- Mocks / Fakes ---

    private class FakeAppSettingsRepo : AppSettingsRepository {
        private val _boxBaseUrlFlow = MutableStateFlow<Result<String?>>(Result.success("http://192.168.0.120"))
        override val boxBaseUrl: Flow<Result<String?>> = _boxBaseUrlFlow.asStateFlow()
        override val isOnboardingCompleted: Flow<Result<Boolean>> = MutableStateFlow(Result.success(true))

        fun emitBoxBaseUrl(url: String?) {
            _boxBaseUrlFlow.value = Result.success(url)
        }

        override suspend fun getBoxBaseUrl(): Result<String?> = _boxBaseUrlFlow.value
        override suspend fun setBoxBaseUrl(url: String): Result<Unit> {
            _boxBaseUrlFlow.value = Result.success(url)
            return Result.success(Unit)
        }
        override suspend fun clearBoxBaseUrl(): Result<Unit> {
            _boxBaseUrlFlow.value = Result.success(null)
            return Result.success(Unit)
        }
        override suspend fun setOnboardingCompleted(completed: Boolean): Result<Unit> = Result.success(Unit)
    }

    private class FakeLocalAuthRepo : AuthRepository {
        val expiredEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
        override val sessionExpiredEvents: Flow<Unit> = expiredEvents
        var shouldLoginFail: Boolean = false
        var loginFailureException: Exception? = null

        private val _sessionStatus = MutableStateFlow<LocalAdminSessionStatus>(
            LocalAdminSessionStatus.Authenticated(LocalAdminUser(1, "admin"))
        )
        override val sessionStatus: Flow<LocalAdminSessionStatus> = _sessionStatus.asStateFlow()

        override suspend fun setup(credentials: LocalAdminCredentials): Result<LocalAdminUser> =
            Result.success(LocalAdminUser(id = 1, username = credentials.username))

        override suspend fun login(credentials: LocalAdminCredentials): Result<Unit> {
            if (shouldLoginFail) {
                return Result.failure(loginFailureException ?: InvalidCredentialsException())
            }
            return Result.success(Unit)
        }

        override suspend fun isInitialized(): Result<Boolean> = Result.success(true)
        override suspend fun changePassword(currentPassword: String, newPassword: String): Result<Unit> = Result.success(Unit)
        override suspend fun getCurrentAdmin(): Result<LocalAdminUser> = Result.success(LocalAdminUser(1, "admin"))
        override suspend fun logout() {
            // Unit return
        }
    }

    private class FakeUserProfileRepository : UserProfileRepository {
        val profiles = mutableMapOf<String, UserProfile>()

        override suspend fun getProfile(userId: String): Result<UserProfile?> {
            return Result.success(profiles[userId])
        }

        override suspend fun syncProfile(profile: UserProfile): Result<UserProfile> {
            profiles[profile.id] = profile
            return Result.success(profile)
        }
    }

    private class FakeCloudAuthRepo : CloudAuthRepository {
        val userFlow = MutableStateFlow<CloudUser?>(
            CloudUser(uid = "user1", email = "parent@example.com", displayName = "Parent Admin", avatarUrl = null)
        )
        override val currentUser: Flow<CloudUser?> = userFlow.asStateFlow()
        override suspend fun signInWithEmail(email: String, password: String): Result<CloudUser> = Result.failure(NotImplementedError())
        override suspend fun signUpWithEmail(email: String, password: String, displayName: String?): Result<CloudUser> = Result.failure(NotImplementedError())
        override suspend fun signInWithGoogle(idToken: String): Result<CloudUser> = Result.failure(NotImplementedError())
        override suspend fun getAccessToken(forceRefresh: Boolean): Result<String> = Result.success("test-token")
        override suspend fun signOut(): Result<Unit> = Result.success(Unit)
        override suspend fun sendPasswordResetEmail(email: String): Result<Unit> = Result.success(Unit)
        override suspend fun sendEmailVerification(): Result<Unit> = Result.success(Unit)
        override suspend fun updateProfile(displayName: String?, photoUrl: String?): Result<CloudUser> = Result.failure(NotImplementedError())
        override suspend fun reloadUser(): Result<CloudUser> = Result.success(userFlow.value!!)
    }

    private class FakeHealthRepo : HealthRepository {
        var filteringEnabled = true
        var pausedUntil: String? = null
        var shouldProbeFail: Boolean = false

        override suspend fun probeHealth(candidateBaseUrl: String): Result<BoxHealth> {
            return if (shouldProbeFail) {
                Result.failure(BoxUnreachableException("Cannot reach box"))
            } else {
                Result.success(
                    BoxHealth(
                        status = "ok",
                        api = "ok",
                        database = "ok",
                        dnsEngine = "ok",
                        activitySync = "ok",
                        filteringEnabled = filteringEnabled
                    )
                )
            }
        }

        override suspend fun getFilteringStatus(): Result<Boolean> = Result.success(filteringEnabled)
        override suspend fun setFilteringStatus(enabled: Boolean): Result<Boolean> {
            filteringEnabled = enabled
            if (enabled) pausedUntil = null
            return Result.success(enabled)
        }
        override suspend fun getFilteringState(): Result<FilteringState> =
            Result.success(FilteringState(filteringEnabled, pausedUntil))
        override suspend fun pauseFiltering(durationMinutes: Int): Result<FilteringState> {
            filteringEnabled = false
            pausedUntil = "2026-11-16T12:00:00Z"
            return Result.success(FilteringState(false, pausedUntil))
        }
        override suspend fun resumeFiltering(): Result<FilteringState> {
            filteringEnabled = true
            pausedUntil = null
            return Result.success(FilteringState(true, null))
        }
        override suspend fun getSystemInfo(): Result<BoxSystemInfo> = Result.success(
            BoxSystemInfo(
                boxName = "NetNest Lite",
                boxModel = "ESP32-WROOM-32"
            )
        )
        override suspend fun factoryReset(): Result<Unit> = Result.success(Unit)
    }

    private class FakePolicyRepo : PolicyRepository {
        val rules = mutableListOf(
            PolicyRule(101, 1, "DOMAIN", "reddit.com", "BLOCK", true),
            PolicyRule(102, 1, "DOMAIN", "discord.com", "BLOCK", true)
        )
        val policiesFlow = MutableStateFlow(
            listOf(Policy(id = 1, name = "Default", rules = rules.toList()))
        )

        override fun observePolicies(): Flow<List<Policy>> = policiesFlow.asStateFlow()
        override fun observePolicy(id: Int): Flow<Policy?> = MutableStateFlow(policiesFlow.value.firstOrNull { it.id == id })
        override suspend fun syncPolicies(): Result<Unit> = Result.success(Unit)
        override suspend fun createPolicy(
            name: String,
            safeSearch: Boolean,
            safeBrowsing: Boolean,
            parentalControl: Boolean,
            rules: List<PolicyRule>
        ): Result<Policy> = Result.failure(NotImplementedError())

        override suspend fun updatePolicy(
            id: Int,
            name: String?,
            safeSearch: Boolean?,
            safeBrowsing: Boolean?,
            parentalControl: Boolean?,
            enabled: Boolean?
        ): Result<Policy> = Result.failure(NotImplementedError())
        override suspend fun deletePolicy(id: Int): Result<Unit> = Result.success(Unit)
        override suspend fun addRule(policyId: Int, type: String, target: String, action: String): Result<PolicyRule> {
            val newRule = PolicyRule(rules.size + 100, policyId, type, target, action, true)
            rules.add(newRule)
            policiesFlow.value = listOf(Policy(id = 1, name = "Default", rules = rules.toList()))
            return Result.success(newRule)
        }
        override suspend fun deleteRule(ruleId: Int): Result<Unit> {
            rules.removeAll { it.id == ruleId }
            policiesFlow.value = listOf(Policy(id = 1, name = "Default", rules = rules.toList()))
            return Result.success(Unit)
        }
    }

    private class FakeDeviceRepo : DeviceRepository {
        val devicesFlow = MutableStateFlow(
            listOf(
                Device(
                    id = 1,
                    name = "MacBook Pro",
                    customName = null,
                    ipAddress = "192.168.0.101",
                    networkIdentifier = "AA:BB:CC:DD:EE:01",
                    profileId = null,
                    overridePolicyId = null,
                    enabled = true,
                    lastSeen = null,
                    isOnline = true,
                    createdAt = "2026-11-16T00:00:00Z",
                    updatedAt = "2026-11-16T00:00:00Z"
                ),
                Device(
                    id = 2,
                    name = "Smart TV",
                    customName = "Living Room TV",
                    ipAddress = "192.168.0.102",
                    networkIdentifier = "AA:BB:CC:DD:EE:02",
                    profileId = null,
                    overridePolicyId = null,
                    enabled = false,
                    lastSeen = null,
                    isOnline = false,
                    createdAt = "2026-11-16T00:00:00Z",
                    updatedAt = "2026-11-16T00:00:00Z"
                )
            )
        )

        override fun observeDevices(): Flow<List<Device>> = devicesFlow.asStateFlow()
        override suspend fun syncDevices(): Result<Unit> = Result.success(Unit)
        override suspend fun addDevice(device: Device): Result<Unit> = Result.success(Unit)
        override suspend fun updateDevice(id: Int, name: String?, customName: String?, profileId: Int?, overridePolicyId: Int?, enabled: Boolean?): Result<Device> {
            val current = devicesFlow.value.first { it.id == id }
            val updated = current.copy(
                customName = customName ?: current.customName,
                enabled = enabled ?: current.enabled
            )
            devicesFlow.value = devicesFlow.value.map { if (it.id == id) updated else it }
            return Result.success(updated)
        }
        override suspend fun deleteDevice(id: Int): Result<Unit> = Result.success(Unit)
    }
}
