package com.vibedevs3.netnest.feature.dashboard.viewmodel

import app.cash.turbine.test
import com.vibedevs3.netnest.domain.activity.model.ActivityEvent
import com.vibedevs3.netnest.domain.activity.model.ActivitySummary
import com.vibedevs3.netnest.domain.activity.model.QueryAction
import com.vibedevs3.netnest.domain.activity.model.TrafficBucket
import com.vibedevs3.netnest.domain.activity.model.TrafficRange
import com.vibedevs3.netnest.domain.activity.model.TrafficSeries
import com.vibedevs3.netnest.domain.activity.model.TrafficTotals
import com.vibedevs3.netnest.domain.activity.repository.ActivityRepository
import com.vibedevs3.netnest.domain.activity.usecase.GetActivityEventsUseCase
import com.vibedevs3.netnest.domain.activity.usecase.GetActivitySummaryUseCase
import com.vibedevs3.netnest.domain.activity.usecase.ObserveTrafficSeriesUseCase
import com.vibedevs3.netnest.domain.activity.usecase.RefreshTrafficSeriesUseCase
import com.vibedevs3.netnest.domain.policy.model.Policy
import com.vibedevs3.netnest.domain.policy.repository.PolicyRepository
import com.vibedevs3.netnest.domain.policy.usecase.ObservePoliciesUseCase
import com.vibedevs3.netnest.domain.profile.model.Profile
import com.vibedevs3.netnest.domain.profile.repository.ProfileRepository
import com.vibedevs3.netnest.domain.profile.usecase.CreateProfileUseCase
import com.vibedevs3.netnest.domain.profile.usecase.ObserveProfilesUseCase
import com.vibedevs3.netnest.domain.auth.model.CloudUser
import com.vibedevs3.netnest.domain.auth.model.LocalAdminCredentials
import com.vibedevs3.netnest.domain.auth.model.LocalAdminSessionStatus
import com.vibedevs3.netnest.domain.auth.model.LocalAdminUser
import com.vibedevs3.netnest.domain.auth.model.ProfileSyncState
import com.vibedevs3.netnest.domain.auth.model.UserProfile
import com.vibedevs3.netnest.domain.auth.repository.AppSettingsRepository
import com.vibedevs3.netnest.domain.auth.repository.AuthRepository
import com.vibedevs3.netnest.domain.auth.repository.CloudAuthRepository
import com.vibedevs3.netnest.domain.auth.repository.UserProfileRepository
import com.vibedevs3.netnest.domain.auth.usecase.GetLocalAdminSessionUseCase
import com.vibedevs3.netnest.domain.auth.usecase.GetUserProfileUseCase
import com.vibedevs3.netnest.domain.auth.usecase.LoginLocalAdminUseCase
import com.vibedevs3.netnest.domain.auth.usecase.LogoutLocalAdminUseCase
import com.vibedevs3.netnest.domain.auth.usecase.SyncUserProfileUseCase
import com.vibedevs3.netnest.domain.auth.exception.InvalidCredentialsException
import com.vibedevs3.netnest.domain.auth.exception.RateLimitedException
import kotlinx.coroutines.flow.MutableSharedFlow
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
import com.vibedevs3.netnest.domain.schedule.model.Schedule
import com.vibedevs3.netnest.domain.schedule.repository.ScheduleRepository
import com.vibedevs3.netnest.domain.schedule.usecase.ObserveSchedulesUseCase
import com.vibedevs3.netnest.feature.dashboard.model.BoxProtectionStatus
import com.vibedevs3.netnest.core.ui.navigation.AppTab
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.util.Locale

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var fakeAuthRepo: FakeCloudAuthRepository
    private lateinit var fakeLocalAuthRepo: FakeAuthRepository
    private lateinit var fakeProfileRepo: FakeUserProfileRepository
    private lateinit var fakeAppSettingsRepo: FakeAppSettingsRepository
    private lateinit var fakeHealthRepo: FakeHealthRepository
    private lateinit var fakeScheduleRepo: FakeScheduleRepository
    private lateinit var fakeDeviceRepo: FakeDeviceRepository
    private lateinit var fakeActivityRepo: FakeActivityRepository
    private lateinit var fakePolicyRepo: FakePolicyRepository
    private lateinit var getUserProfileUseCase: GetUserProfileUseCase
    private lateinit var syncUserProfileUseCase: SyncUserProfileUseCase
    private lateinit var probeBoxHealthUseCase: ProbeBoxHealthUseCase
    private lateinit var logoutLocalAdminUseCase: LogoutLocalAdminUseCase
    private lateinit var setFilteringStatusUseCase: SetFilteringStatusUseCase
    private lateinit var observeSchedulesUseCase: ObserveSchedulesUseCase
    private lateinit var observeDevicesUseCase: ObserveDevicesUseCase
    private lateinit var getActivitySummaryUseCase: GetActivitySummaryUseCase
    private lateinit var viewModel: DashboardViewModel

    /** Locale captured before pinning, so the JVM is restored for other classes. */
    private lateinit var originalLocale: Locale

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        // Time rendering depends on locale (AM/PM text, digit set); pin it so the
        // assertions describe the product contract, not the build machine.
        originalLocale = Locale.getDefault()
        Locale.setDefault(Locale.US)
        fakeAuthRepo = FakeCloudAuthRepository()
        fakeLocalAuthRepo = FakeAuthRepository()
        fakeProfileRepo = FakeUserProfileRepository()
        fakeAppSettingsRepo = FakeAppSettingsRepository()
        fakeHealthRepo = FakeHealthRepository()
        fakeScheduleRepo = FakeScheduleRepository()
        fakeDeviceRepo = FakeDeviceRepository()
        fakeActivityRepo = FakeActivityRepository()
        fakePolicyRepo = FakePolicyRepository()
        getUserProfileUseCase = GetUserProfileUseCase(fakeProfileRepo)
        syncUserProfileUseCase = SyncUserProfileUseCase(fakeProfileRepo)
        probeBoxHealthUseCase = ProbeBoxHealthUseCase(fakeHealthRepo)
        logoutLocalAdminUseCase = LogoutLocalAdminUseCase(fakeLocalAuthRepo)
        setFilteringStatusUseCase = SetFilteringStatusUseCase(fakeHealthRepo)
        observeSchedulesUseCase = ObserveSchedulesUseCase(fakeScheduleRepo)
        observeDevicesUseCase = ObserveDevicesUseCase(fakeDeviceRepo)
        getActivitySummaryUseCase = GetActivitySummaryUseCase(fakeActivityRepo)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
        Locale.setDefault(originalLocale)
    }

    private fun createViewModel(
        observeProfilesUseCase: ObserveProfilesUseCase? = null,
        getActivityEventsUseCase: GetActivityEventsUseCase? = null,
        toggleScheduleUseCase: com.vibedevs3.netnest.domain.schedule.usecase.ToggleScheduleUseCase? = null,
        pauseScheduleUseCase: com.vibedevs3.netnest.domain.schedule.usecase.PauseScheduleUseCase? = null,
        resumeScheduleUseCase: com.vibedevs3.netnest.domain.schedule.usecase.ResumeScheduleUseCase? = null,
        createProfileUseCase: CreateProfileUseCase? = null,
        updateDeviceUseCase: UpdateDeviceUseCase? = null
    ): DashboardViewModel {
        return DashboardViewModel(
            cloudAuthRepository = fakeAuthRepo,
            getUserProfileUseCase = getUserProfileUseCase,
            syncUserProfileUseCase = syncUserProfileUseCase,
            appSettingsRepository = fakeAppSettingsRepo,
            probeBoxHealthUseCase = probeBoxHealthUseCase,
            logoutLocalAdminUseCase = logoutLocalAdminUseCase,
            setFilteringStatusUseCase = setFilteringStatusUseCase,
            observeSchedulesUseCase = observeSchedulesUseCase,
            observeDevicesUseCase = observeDevicesUseCase,
            syncDevicesUseCase = SyncDevicesUseCase(fakeDeviceRepo),
            getActivitySummaryUseCase = getActivitySummaryUseCase,
            createProfileUseCase = createProfileUseCase ?: CreateProfileUseCase(FakeChildProfileRepository()),
            updateDeviceUseCase = updateDeviceUseCase ?: UpdateDeviceUseCase(fakeDeviceRepo),
            observeProfilesUseCase = observeProfilesUseCase,
            getActivityEventsUseCase = getActivityEventsUseCase,
            toggleScheduleUseCase = toggleScheduleUseCase,
            pauseScheduleUseCase = pauseScheduleUseCase,
            resumeScheduleUseCase = resumeScheduleUseCase,
            getLocalAdminSessionUseCase = GetLocalAdminSessionUseCase(fakeLocalAuthRepo),
            loginLocalAdminUseCase = LoginLocalAdminUseCase(fakeLocalAuthRepo)
        )
    }

    /**
     * Wires the Home dashboard read models (traffic, box info, live pause and
     * policy counts) so the new Home surface is exercised end to end.
     */
    private fun createHomeViewModel(): DashboardViewModel = DashboardViewModel(
        cloudAuthRepository = fakeAuthRepo,
        getUserProfileUseCase = getUserProfileUseCase,
        syncUserProfileUseCase = syncUserProfileUseCase,
        appSettingsRepository = fakeAppSettingsRepo,
        probeBoxHealthUseCase = probeBoxHealthUseCase,
        logoutLocalAdminUseCase = logoutLocalAdminUseCase,
        setFilteringStatusUseCase = setFilteringStatusUseCase,
        observeSchedulesUseCase = observeSchedulesUseCase,
        observeDevicesUseCase = observeDevicesUseCase,
        syncDevicesUseCase = SyncDevicesUseCase(fakeDeviceRepo),
        getActivitySummaryUseCase = getActivitySummaryUseCase,
        createProfileUseCase = CreateProfileUseCase(FakeChildProfileRepository()),
        updateDeviceUseCase = UpdateDeviceUseCase(fakeDeviceRepo),
        observeTrafficSeriesUseCase = ObserveTrafficSeriesUseCase(fakeActivityRepo),
        refreshTrafficSeriesUseCase = RefreshTrafficSeriesUseCase(fakeActivityRepo),
        getSystemInfoUseCase = GetSystemInfoUseCase(fakeHealthRepo),
        getFilteringStateUseCase = GetFilteringStateUseCase(fakeHealthRepo),
        pauseFilteringUseCase = PauseFilteringUseCase(fakeHealthRepo),
        resumeFilteringUseCase = ResumeFilteringUseCase(fakeHealthRepo),
        observePoliciesUseCase = ObservePoliciesUseCase(fakePolicyRepo),
        getLocalAdminSessionUseCase = GetLocalAdminSessionUseCase(fakeLocalAuthRepo),
        loginLocalAdminUseCase = LoginLocalAdminUseCase(fakeLocalAuthRepo)
    )

    private fun configureBoxReady(boxUrl: String = "http://192.168.1.100:8000") {
        fakeAppSettingsRepo.emitBoxBaseUrl(boxUrl)
        fakeHealthRepo.probeResult = Result.success(
            BoxHealth(status = "ok", api = "ok", database = "ok", dnsEngine = "ok", activitySync = "idle")
        )
    }

    @Test
    fun `initial state maps authenticated user to UI model`() = runTest(testDispatcher) {
        val testUser = CloudUser(
            uid = "12345",
            email = "parent@netnest.com",
            displayName = "NetNest Parent"
        )
        fakeAuthRepo.emitUser(testUser)

        viewModel = createViewModel()
        testScheduler.advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertFalse(state.isLoading)
            assertNotNull(state.user)
            assertEquals("parent@netnest.com", state.user?.email)
            assertEquals("NetNest Parent", state.user?.displayName)
            assertEquals("NE", state.user?.initials)
        }
    }

    @Test
    fun `initial mount triggers profile reconciliation and sets Synced state when profile exists`() = runTest(testDispatcher) {
        val testUser = CloudUser(uid = "user_123", email = "test@domain.com", displayName = "Existing User")
        fakeAuthRepo.emitUser(testUser)
        fakeProfileRepo.profiles["user_123"] = UserProfile(
            id = "user_123",
            email = "test@domain.com",
            displayName = "Existing User",
            avatarUrl = null,
            provider = "password"
        )

        viewModel = createViewModel()
        testScheduler.advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            val syncState = state.profileSyncState
            assertInstanceOf(ProfileSyncState.Synced::class.java, syncState)
            assertEquals("user_123", (syncState as ProfileSyncState.Synced).profile.id)
        }
    }

    @Test
    fun `profile reconciliation updates user role and avatarUrl in UI state`() = runTest(testDispatcher) {
        val testUser = CloudUser(uid = "user_789", email = "mother@domain.com", displayName = "Initial Name")
        fakeAuthRepo.emitUser(testUser)
        fakeProfileRepo.profiles["user_789"] = UserProfile(
            id = "user_789",
            email = "mother@domain.com",
            displayName = "Mother Name",
            avatarUrl = "https://example.com/avatar.png",
            role = "mother",
            provider = "password"
        )

        viewModel = createViewModel()
        testScheduler.advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertEquals("Mother Name", state.user?.displayName)
            assertEquals("mother", state.user?.role)
            assertEquals("https://example.com/avatar.png", state.user?.avatarUrl)
        }
    }

    @Test
    fun `initial mount triggers lazy sync when profile does not exist and sets Synced state`() = runTest(testDispatcher) {
        val testUser = CloudUser(uid = "user_456", email = "new@domain.com", displayName = "New User")
        fakeAuthRepo.emitUser(testUser)

        viewModel = createViewModel()
        testScheduler.advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            val syncState = state.profileSyncState
            assertInstanceOf(ProfileSyncState.Synced::class.java, syncState)
            assertEquals("user_456", (syncState as ProfileSyncState.Synced).profile.id)
            assertEquals("new@domain.com", fakeProfileRepo.profiles["user_456"]?.email)
        }
    }

    @Test
    fun `initial mount sets Failed state when profile retrieval fails`() = runTest(testDispatcher) {
        val testUser = CloudUser(uid = "user_err", email = "err@domain.com", displayName = "Error User")
        fakeAuthRepo.emitUser(testUser)
        fakeProfileRepo.getProfileFailure = RuntimeException("PostgREST network timeout")

        viewModel = createViewModel()
        testScheduler.advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            val syncState = state.profileSyncState
            assertInstanceOf(ProfileSyncState.Failed::class.java, syncState)
            assertEquals("PostgREST network timeout", (syncState as ProfileSyncState.Failed).error.message)
            assertTrue(syncState.canRetry)
        }
    }

    @Test
    fun `initial mount sets Failed state when lazy sync fails`() = runTest(testDispatcher) {
        val testUser = CloudUser(uid = "user_sync_err", email = "sync_err@domain.com", displayName = "Sync Error User")
        fakeAuthRepo.emitUser(testUser)
        fakeProfileRepo.syncProfileFailure = RuntimeException("Supabase 500 internal error")

        viewModel = createViewModel()
        testScheduler.advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            val syncState = state.profileSyncState
            assertInstanceOf(ProfileSyncState.Failed::class.java, syncState)
            assertEquals("Supabase 500 internal error", (syncState as ProfileSyncState.Failed).error.message)
        }
    }

    @Test
    fun `retryProfileSync retries sync and transitions from Failed to Synced on success`() = runTest(testDispatcher) {
        val testUser = CloudUser(uid = "user_retry", email = "retry@domain.com", displayName = "Retry User")
        fakeAuthRepo.emitUser(testUser)
        fakeProfileRepo.getProfileFailure = RuntimeException("Initial failure")

        viewModel = createViewModel()
        testScheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.profileSyncState is ProfileSyncState.Failed)

        // Clear failure so retry succeeds
        fakeProfileRepo.getProfileFailure = null
        fakeProfileRepo.syncProfileFailure = null

        viewModel.retryProfileSync()
        testScheduler.advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertInstanceOf(ProfileSyncState.Synced::class.java, state.profileSyncState)
        }
    }

    @Test
    fun `signOut successfully emits NavigateToAuth navigation event and resets profileSyncState`() = runTest(testDispatcher) {
        fakeAuthRepo.emitUser(CloudUser(uid = "123", email = "test@domain.com", displayName = "Test"))
        viewModel = createViewModel()
        testScheduler.advanceUntilIdle()

        viewModel.navigationEvents.test {
            viewModel.signOut()
            testScheduler.advanceUntilIdle()

            val event = awaitItem()
            assertEquals(DashboardNavigationEvent.NavigateToAuth, event)
        }

        assertTrue(fakeLocalAuthRepo.logoutCalled)

        viewModel.uiState.test {
            val state = awaitItem()
            assertEquals(ProfileSyncState.NotStarted, state.profileSyncState)
        }
    }

    @Test
    fun `signOut failure updates error message in UI state`() = runTest(testDispatcher) {
        fakeAuthRepo.emitUser(CloudUser(uid = "123", email = "test@domain.com", displayName = "Test"))
        fakeAuthRepo.shouldSignOutFail = true
        viewModel = createViewModel()
        testScheduler.advanceUntilIdle()

        viewModel.signOut()
        testScheduler.advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertEquals("Sign out network error", state.errorMessage)
        }
    }

    @Test
    fun `initial selectedTab is HOME and selectTab updates state`() = runTest(testDispatcher) {
        viewModel = createViewModel()
        testScheduler.advanceUntilIdle()

        assertEquals(AppTab.HOME, viewModel.uiState.value.selectedTab)

        viewModel.selectTab(AppTab.CHILDREN)
        assertEquals(AppTab.CHILDREN, viewModel.uiState.value.selectedTab)

        viewModel.selectTab(AppTab.DEVICES)
        assertEquals(AppTab.DEVICES, viewModel.uiState.value.selectedTab)

        viewModel.selectTab(AppTab.MORE)
        assertEquals(AppTab.MORE, viewModel.uiState.value.selectedTab)
    }

    @Test
    fun `re-emission of currentUser does not wipe existing profile role and avatarUrl`() = runTest(testDispatcher) {
        val testUser = CloudUser(uid = "user_role_preserve", email = "father@domain.com", displayName = "Father Initial")
        fakeAuthRepo.emitUser(testUser)
        fakeProfileRepo.profiles["user_role_preserve"] = UserProfile(
            id = "user_role_preserve",
            email = "father@domain.com",
            displayName = "Father Name",
            avatarUrl = "https://example.com/avatar.png",
            role = "father",
            provider = "password"
        )

        viewModel = createViewModel()
        testScheduler.advanceUntilIdle()

        assertEquals("father", viewModel.uiState.value.user?.role)
        assertEquals("Father Name", viewModel.uiState.value.user?.displayName)

        // Re-emit currentUser (e.g. token refresh / reload without role in CloudUser)
        val refreshedUser = CloudUser(uid = "user_role_preserve", email = "father@domain.com", displayName = "Father Refreshed")
        fakeAuthRepo.emitUser(refreshedUser)
        testScheduler.advanceUntilIdle()

        // Role and avatar must be preserved
        val state = viewModel.uiState.value
        assertEquals("father", state.user?.role)
        assertEquals("https://example.com/avatar.png", state.user?.avatarUrl)
    }

    @Test
    fun `initial state when boxBaseUrl is null has isBoxConfigured false and isBoxReachable false`() = runTest(testDispatcher) {
        fakeAppSettingsRepo.emitBoxBaseUrl(null)
        viewModel = createViewModel()
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isBoxConfigured)
        assertFalse(state.isBoxReachable)
        assertNull(state.configuredBoxUrl)
    }

    @Test
    fun `when boxBaseUrl is emitted and probe succeeds, isBoxConfigured and isBoxReachable are true`() = runTest(testDispatcher) {
        val testUrl = "http://192.168.0.171:8000"
        fakeHealthRepo.probeResult = Result.success(
            BoxHealth(
                status = "ok",
                api = "ok",
                database = "ok",
                dnsEngine = "healthy",
                activitySync = "idle"
            )
        )

        viewModel = createViewModel()
        testScheduler.advanceUntilIdle()

        fakeAppSettingsRepo.emitBoxBaseUrl(testUrl)
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.isBoxConfigured)
        assertTrue(state.isBoxReachable)
        assertEquals(testUrl, state.configuredBoxUrl)
        assertEquals(testUrl, fakeHealthRepo.lastProbedUrl)
    }

    @Test
    fun `when boxBaseUrl is emitted and probe fails, isBoxConfigured is true but isBoxReachable is false`() = runTest(testDispatcher) {
        val testUrl = "http://192.168.0.171:8000"
        fakeHealthRepo.probeResult = Result.failure(Exception("Connection refused"))

        viewModel = createViewModel()
        testScheduler.advanceUntilIdle()

        fakeAppSettingsRepo.emitBoxBaseUrl(testUrl)
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.isBoxConfigured)
        assertFalse(state.isBoxReachable)
        assertEquals(testUrl, state.configuredBoxUrl)
    }

    @Test
    fun `retryBoxConnection triggers probeBoxHealthUseCase for configured url`() = runTest(testDispatcher) {
        val testUrl = "http://192.168.0.171:8000"
        fakeHealthRepo.probeResult = Result.failure(Exception("Connection refused"))

        viewModel = createViewModel()
        testScheduler.advanceUntilIdle()

        fakeAppSettingsRepo.emitBoxBaseUrl(testUrl)
        testScheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isBoxReachable)

        // Fix health check and retry
        fakeHealthRepo.probeResult = Result.success(
            BoxHealth(
                status = "ok",
                api = "ok",
                database = "ok",
                dnsEngine = "healthy",
                activitySync = "idle"
            )
        )
        fakeHealthRepo.lastProbedUrl = null

        viewModel.retryBoxConnection()
        testScheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isBoxReachable)
        assertEquals(testUrl, fakeHealthRepo.lastProbedUrl)
    }

    @Test
    fun `when boxBaseUrl is cleared, both isBoxConfigured and isBoxReachable become false`() = runTest(testDispatcher) {
        val testUrl = "http://192.168.0.171:8000"
        fakeHealthRepo.probeResult = Result.success(
            BoxHealth(status = "ok", api = "ok", database = "ok", dnsEngine = "ok", activitySync = "ok")
        )

        viewModel = createViewModel()
        testScheduler.advanceUntilIdle()

        fakeAppSettingsRepo.emitBoxBaseUrl(testUrl)
        testScheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isBoxConfigured)
        assertTrue(viewModel.uiState.value.isBoxReachable)

        // Clear configured URL (unpair)
        fakeAppSettingsRepo.emitBoxBaseUrl(null)
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isBoxConfigured)
        assertFalse(state.isBoxReachable)
        assertNull(state.configuredBoxUrl)
    }

    @Test
    fun `health probe success verifies box reachability and updates protection to PROTECTED when filtering is enabled`() = runTest(testDispatcher) {
        val testUrl = "http://192.168.0.171:8000"
        fakeHealthRepo.probeResult = Result.success(
            BoxHealth(
                status = "ok",
                api = "ok",
                database = "ok",
                dnsEngine = "ok",
                activitySync = "idle",
                filteringEnabled = true
            )
        )

        viewModel = createViewModel()
        testScheduler.advanceUntilIdle()

        fakeAppSettingsRepo.emitBoxBaseUrl(testUrl)
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.isBoxConfigured)
        assertTrue(state.isBoxReachable)
        assertTrue(state.isBoxConnected)
        assertEquals(BoxProtectionStatus.PROTECTED, state.protectionStatus)
        assertTrue(state.isFilteringEnabled)
        assertEquals(testUrl, state.configuredBoxUrl)
        assertNull(state.errorMessage)
        assertFalse(state.isCheckingReachability)
    }

    @Test
    fun `health probe with disabled filtering sets NOT_PROTECTED`() = runTest(testDispatcher) {
        val testUrl = "http://192.168.0.171:8000"
        fakeHealthRepo.probeResult = Result.success(
            BoxHealth(
                status = "ok",
                api = "ok",
                database = "ok",
                dnsEngine = "ok",
                activitySync = "idle",
                filteringEnabled = false
            )
        )

        viewModel = createViewModel()
        testScheduler.advanceUntilIdle()

        fakeAppSettingsRepo.emitBoxBaseUrl(testUrl)
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.isBoxReachable)
        assertEquals(BoxProtectionStatus.NOT_PROTECTED, state.protectionStatus)
        assertFalse(state.isFilteringEnabled)
    }

    @Test
    fun `toggleGlobalFiltering updates filteringEnabled and protectionStatus on success`() = runTest(testDispatcher) {
        val testUrl = "http://192.168.0.171:8000"
        fakeHealthRepo.probeResult = Result.success(
            BoxHealth(status = "ok", api = "ok", database = "ok", dnsEngine = "ok", activitySync = "idle", filteringEnabled = true)
        )

        viewModel = createViewModel()
        testScheduler.advanceUntilIdle()

        fakeAppSettingsRepo.emitBoxBaseUrl(testUrl)
        testScheduler.advanceUntilIdle()

        assertEquals(BoxProtectionStatus.PROTECTED, viewModel.uiState.value.protectionStatus)
        assertTrue(viewModel.uiState.value.isFilteringEnabled)

        viewModel.toggleGlobalFiltering(false)
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isFilteringEnabled)
        assertEquals(BoxProtectionStatus.NOT_PROTECTED, state.protectionStatus)
        assertFalse(state.isTogglingFiltering)
        assertNull(state.errorMessage)
    }

    @Test
    fun `toggleGlobalFiltering failure sets errorMessage and retains previous state`() = runTest(testDispatcher) {
        val testUrl = "http://192.168.0.171:8000"
        fakeHealthRepo.probeResult = Result.success(
            BoxHealth(status = "ok", api = "ok", database = "ok", dnsEngine = "ok", activitySync = "idle", filteringEnabled = true)
        )

        viewModel = createViewModel()
        testScheduler.advanceUntilIdle()

        fakeAppSettingsRepo.emitBoxBaseUrl(testUrl)
        testScheduler.advanceUntilIdle()

        fakeHealthRepo.setFilteringResult = Result.failure(Exception("Box network timeout"))

        viewModel.toggleGlobalFiltering(false)
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.isFilteringEnabled)
        assertEquals(BoxProtectionStatus.PROTECTED, state.protectionStatus)
        assertFalse(state.isTogglingFiltering)
        assertEquals("Box network timeout", state.errorMessage)
    }

    @Test
    fun `toggleGlobalFiltering does nothing when box is unreachable`() = runTest(testDispatcher) {
        viewModel = createViewModel()
        testScheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isBoxReachable)

        viewModel.toggleGlobalFiltering(false)
        testScheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isTogglingFiltering)
        assertNull(viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `connected state with protected status displays PROTECTED`() = runTest(testDispatcher) {
        val testUrl = "http://192.168.0.171:8000"
        fakeHealthRepo.probeResult = Result.success(
            BoxHealth(status = "ok", api = "ok", database = "ok", dnsEngine = "ok", activitySync = "idle")
        )

        viewModel = createViewModel()
        testScheduler.advanceUntilIdle()

        fakeAppSettingsRepo.emitBoxBaseUrl(testUrl)
        testScheduler.advanceUntilIdle()

        viewModel.updateProtectionStatus(BoxProtectionStatus.PROTECTED)
        val state = viewModel.uiState.value
        assertTrue(state.isBoxReachable)
        assertTrue(state.isBoxConnected)
        assertEquals(BoxProtectionStatus.PROTECTED, state.protectionStatus)
    }

    @Test
    fun `connected state with disabled protection displays NOT_PROTECTED`() = runTest(testDispatcher) {
        val testUrl = "http://192.168.0.171:8000"
        fakeHealthRepo.probeResult = Result.success(
            BoxHealth(status = "ok", api = "ok", database = "ok", dnsEngine = "ok", activitySync = "idle")
        )

        viewModel = createViewModel()
        testScheduler.advanceUntilIdle()

        fakeAppSettingsRepo.emitBoxBaseUrl(testUrl)
        testScheduler.advanceUntilIdle()

        viewModel.updateProtectionStatus(BoxProtectionStatus.NOT_PROTECTED)
        val state = viewModel.uiState.value
        assertTrue(state.isBoxReachable)
        assertTrue(state.isBoxConnected)
        assertEquals(BoxProtectionStatus.NOT_PROTECTED, state.protectionStatus)
    }

    @Test
    fun `box unreachable resets protectionStatus to UNAVAILABLE`() = runTest(testDispatcher) {
        val testUrl = "http://192.168.0.171:8000"
        fakeHealthRepo.probeResult = Result.success(
            BoxHealth(status = "ok", api = "ok", database = "ok", dnsEngine = "ok", activitySync = "idle")
        )

        viewModel = createViewModel()
        testScheduler.advanceUntilIdle()

        fakeAppSettingsRepo.emitBoxBaseUrl(testUrl)
        testScheduler.advanceUntilIdle()

        viewModel.updateProtectionStatus(BoxProtectionStatus.PROTECTED)
        assertEquals(BoxProtectionStatus.PROTECTED, viewModel.uiState.value.protectionStatus)

        // Health probe fails on next check
        fakeHealthRepo.probeResult = Result.failure(Exception("Connection lost"))
        viewModel.retryBoxConnection()
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isBoxReachable)
        assertFalse(state.isBoxConnected)
        assertEquals(BoxProtectionStatus.UNAVAILABLE, state.protectionStatus)
    }

    @Test
    fun `box unconfigured resets protectionStatus to UNAVAILABLE`() = runTest(testDispatcher) {
        val testUrl = "http://192.168.0.171:8000"
        fakeHealthRepo.probeResult = Result.success(
            BoxHealth(status = "ok", api = "ok", database = "ok", dnsEngine = "ok", activitySync = "idle")
        )

        viewModel = createViewModel()
        testScheduler.advanceUntilIdle()

        fakeAppSettingsRepo.emitBoxBaseUrl(testUrl)
        testScheduler.advanceUntilIdle()

        viewModel.updateProtectionStatus(BoxProtectionStatus.PROTECTED)
        assertEquals(BoxProtectionStatus.PROTECTED, viewModel.uiState.value.protectionStatus)

        // Unpair box
        fakeAppSettingsRepo.emitBoxBaseUrl(null)
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isBoxConfigured)
        assertFalse(state.isBoxReachable)
        assertFalse(state.isBoxConnected)
        assertEquals(BoxProtectionStatus.UNAVAILABLE, state.protectionStatus)
    }

    @Test
    fun `refreshDashboard with isPullToRefresh sets isRefreshing and updates reachability on success`() = runTest(testDispatcher) {
        val testUrl = "http://192.168.0.171:8000"
        fakeHealthRepo.probeResult = Result.success(
            BoxHealth(status = "ok", api = "ok", database = "ok", dnsEngine = "ok", activitySync = "idle")
        )

        viewModel = createViewModel()
        testScheduler.advanceUntilIdle()

        fakeAppSettingsRepo.emitBoxBaseUrl(testUrl)
        testScheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isBoxReachable)
        assertFalse(viewModel.uiState.value.isRefreshing)
        assertNotNull(viewModel.uiState.value.lastCheckedTimestamp)

        // Trigger pull-to-refresh
        viewModel.refreshDashboard(isPullToRefresh = true)
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isRefreshing)
        assertTrue(state.isBoxReachable)
        assertNotNull(state.lastCheckedTimestamp)
    }

    @Test
    fun `refreshDashboard with probe failure sets isBoxReachable to false and resets isRefreshing`() = runTest(testDispatcher) {
        val testUrl = "http://192.168.0.171:8000"
        fakeHealthRepo.probeResult = Result.success(
            BoxHealth(status = "ok", api = "ok", database = "ok", dnsEngine = "ok", activitySync = "idle")
        )

        viewModel = createViewModel()
        testScheduler.advanceUntilIdle()

        fakeAppSettingsRepo.emitBoxBaseUrl(testUrl)
        testScheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isBoxReachable)

        // Now probe fails
        fakeHealthRepo.probeResult = Result.failure(Exception("Box went offline"))
        viewModel.refreshDashboard(isPullToRefresh = true)
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isRefreshing)
        assertFalse(state.isBoxReachable)
        assertEquals(BoxProtectionStatus.UNAVAILABLE, state.protectionStatus)
    }

    @Test
    fun `onResumeRevalidate immediately probes when box is currently unreachable`() = runTest(testDispatcher) {
        val testUrl = "http://192.168.0.171:8000"
        fakeHealthRepo.probeResult = Result.failure(Exception("Unreachable"))

        viewModel = createViewModel()
        testScheduler.advanceUntilIdle()

        fakeAppSettingsRepo.emitBoxBaseUrl(testUrl)
        testScheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isBoxReachable)

        // Box comes back online
        fakeHealthRepo.probeResult = Result.success(
            BoxHealth(status = "ok", api = "ok", database = "ok", dnsEngine = "ok", activitySync = "idle")
        )

        viewModel.onResumeRevalidate()
        testScheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isBoxReachable)
    }

    @Test
    fun `observing policies publishes total and active counts for layer two`() = runTest(testDispatcher) {
        fakePolicyRepo.emitPolicies(
            listOf(
                Policy(id = 1, name = "Kids", enabled = true),
                Policy(id = 2, name = "Guests", enabled = false),
                Policy(id = 3, name = "Study", enabled = true)
            )
        )

        viewModel = createHomeViewModel()
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(3, state.totalPoliciesCount)
        assertEquals(2, state.activePoliciesCount)
    }

    @Test
    fun `observing traffic series publishes the persisted snapshot for today`() = runTest(testDispatcher) {
        val series = trafficSeries(TrafficRange.TODAY, total = 240, blocked = 40)
        fakeActivityRepo.emitTraffic(series)

        viewModel = createHomeViewModel()
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(series, state.trafficSeries)
        assertEquals(TrafficRange.TODAY, state.trafficRange)
        assertFalse(state.isLoadingTraffic)
    }

    @Test
    fun `selecting traffic range switches range and refreshes timeseries`() = runTest(testDispatcher) {
        viewModel = createHomeViewModel()
        testScheduler.advanceUntilIdle()

        fakeAppSettingsRepo.emitBoxBaseUrl(TEST_BOX_URL)
        testScheduler.advanceUntilIdle()

        assertEquals(TrafficRange.TODAY, viewModel.uiState.value.trafficRange)

        viewModel.selectTrafficRange(TrafficRange.SEVEN_DAYS)
        testScheduler.advanceUntilIdle()

        assertEquals(TrafficRange.SEVEN_DAYS, viewModel.uiState.value.trafficRange)
        assertEquals(TrafficRange.SEVEN_DAYS, fakeActivityRepo.lastRefreshRange)
    }

    @Test
    fun `selecting same traffic range does not trigger redundant refresh`() = runTest(testDispatcher) {
        viewModel = createHomeViewModel()
        testScheduler.advanceUntilIdle()

        fakeAppSettingsRepo.emitBoxBaseUrl(TEST_BOX_URL)
        testScheduler.advanceUntilIdle()

        val initialCallCount = fakeActivityRepo.refreshCallCount
        viewModel.selectTrafficRange(TrafficRange.TODAY)
        testScheduler.advanceUntilIdle()

        assertEquals(initialCallCount, fakeActivityRepo.refreshCallCount)
    }

    @Test
    fun `refreshing a reachable box loads system info, filtering state and traffic`() = runTest(testDispatcher) {
        viewModel = createHomeViewModel()
        testScheduler.advanceUntilIdle()

        fakeAppSettingsRepo.emitBoxBaseUrl(TEST_BOX_URL)
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("NetNest One", state.systemInfo?.boxName)
        assertEquals("NetNest One", state.systemInfo?.boxModel)
        assertEquals("1.0.0", state.systemInfo?.firmwareVersion)
        assertEquals("192.168.0.10", state.systemInfo?.lanIp)
        assertEquals(53, state.systemInfo?.dnsPort)
        assertTrue(state.isFilteringEnabled)
        assertNull(state.filteringPausedUntil)
        assertEquals(1, fakeActivityRepo.refreshCallCount)
        assertEquals(TrafficRange.TODAY, fakeActivityRepo.lastRefreshRange)
        assertEquals(java.time.ZoneId.systemDefault().id, fakeActivityRepo.lastRefreshTimezone)
    }

    @Test
    fun `pauseProtection adopts the server pause window and marks protection paused`() = runTest(testDispatcher) {
        viewModel = createHomeViewModel()
        testScheduler.advanceUntilIdle()
        fakeAppSettingsRepo.emitBoxBaseUrl(TEST_BOX_URL)
        testScheduler.advanceUntilIdle()

        viewModel.pauseProtection(30)
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isFilteringEnabled)
        assertEquals("2026-10-27T11:30:00Z", state.filteringPausedUntil)
        assertFalse(state.isPausingFiltering)
        assertEquals(BoxProtectionStatus.NOT_PROTECTED, state.protectionStatus)
        assertNull(state.errorMessage)
    }

    @Test
    fun `pauseProtection failure keeps filtering on and surfaces the error`() = runTest(testDispatcher) {
        viewModel = createHomeViewModel()
        testScheduler.advanceUntilIdle()
        fakeAppSettingsRepo.emitBoxBaseUrl(TEST_BOX_URL)
        testScheduler.advanceUntilIdle()

        fakeHealthRepo.pauseResult = Result.failure(Exception("Box rejected the pause"))

        viewModel.pauseProtection(30)
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.isFilteringEnabled)
        assertNull(state.filteringPausedUntil)
        assertFalse(state.isPausingFiltering)
        assertEquals("Box rejected the pause", state.errorMessage)
    }

    @Test
    fun `resumeProtection clears the pause window and restores protection`() = runTest(testDispatcher) {
        viewModel = createHomeViewModel()
        testScheduler.advanceUntilIdle()
        fakeAppSettingsRepo.emitBoxBaseUrl(TEST_BOX_URL)
        testScheduler.advanceUntilIdle()

        viewModel.pauseProtection(15)
        testScheduler.advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isFilteringEnabled)

        viewModel.resumeProtection()
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.isFilteringEnabled)
        assertNull(state.filteringPausedUntil)
        assertFalse(state.isPausingFiltering)
        assertEquals(BoxProtectionStatus.PROTECTED, state.protectionStatus)
    }

    @Test
    fun `pauseProtection is ignored while the box is unreachable`() = runTest(testDispatcher) {
        viewModel = createHomeViewModel()
        testScheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isBoxReachable)

        viewModel.pauseProtection(30)
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.isFilteringEnabled)
        assertNull(state.filteringPausedUntil)
        assertFalse(state.isPausingFiltering)
    }

    @Test
    fun `toggling filtering back on clears the server pause window`() = runTest(testDispatcher) {
        viewModel = createHomeViewModel()
        testScheduler.advanceUntilIdle()
        fakeAppSettingsRepo.emitBoxBaseUrl(TEST_BOX_URL)
        testScheduler.advanceUntilIdle()

        viewModel.pauseProtection(30)
        testScheduler.advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.filteringPausedUntil)

        viewModel.toggleGlobalFiltering(true)
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.isFilteringEnabled)
        assertNull(state.filteringPausedUntil)
        assertEquals(BoxProtectionStatus.PROTECTED, state.protectionStatus)
    }

    @Test
    fun `active schedules expose only schedules in effect right now`() = runTest(testDispatcher) {
        fakeScheduleRepo.emitSchedules(
            listOf(
                Schedule(
                    id = 1,
                    name = "Bedtime",
                    policyId = 1,
                    days = "0,1,2,3,4,5,6",
                    startTime = "00:00",
                    endTime = "23:59",
                    timezone = "UTC",
                    enabled = true
                ),
                Schedule(
                    id = 2,
                    name = "Homework",
                    policyId = 2,
                    days = "0,1,2,3,4,5,6",
                    startTime = "00:00",
                    endTime = "23:59",
                    timezone = "Asia/Dhaka",
                    enabled = false
                )
            )
        )

        viewModel = createHomeViewModel()
        testScheduler.advanceUntilIdle()

        val active = viewModel.uiState.value.activeSchedules
        assertEquals(1, active.size)
        assertEquals("Bedtime", active.first().name)
        assertEquals("12:00 AM – 11:59 PM", active.first().windowLabel)
    }

    private fun trafficSeries(
        range: TrafficRange,
        total: Int,
        blocked: Int
    ) = TrafficSeries(
        range = range,
        bucket = range.defaultBucket,
        timezone = "Asia/Dhaka",
        generatedAtMillis = System.currentTimeMillis(),
        totals = TrafficTotals(total = total, blocked = blocked, allowed = total - blocked),
        buckets = listOf(
            TrafficBucket(
                startLocal = "2026-10-27T00:00:00+06:00",
                startEpochMillis = 1_793_000_000_000L,
                total = total,
                blocked = blocked,
                allowed = total - blocked
            )
        )
    )

    private companion object {
        const val TEST_BOX_URL = "http://192.168.0.171:8000"
    }

    private class FakeUserProfileRepository : UserProfileRepository {
        val profiles = mutableMapOf<String, UserProfile>()
        var getProfileFailure: Throwable? = null
        var syncProfileFailure: Throwable? = null

        override suspend fun getProfile(userId: String): Result<UserProfile?> {
            getProfileFailure?.let { return Result.failure(it) }
            return Result.success(profiles[userId])
        }

        override suspend fun syncProfile(profile: UserProfile): Result<UserProfile> {
            syncProfileFailure?.let { return Result.failure(it) }
            profiles[profile.id] = profile
            return Result.success(profile)
        }
    }

    private class FakeAppSettingsRepository : AppSettingsRepository {
        private val _onboardingFlow = MutableStateFlow<Result<Boolean>>(Result.success(false))
        override val isOnboardingCompleted: Flow<Result<Boolean>> = _onboardingFlow.asStateFlow()

        private val _boxBaseUrlFlow = MutableStateFlow<Result<String?>>(Result.success(null))
        override val boxBaseUrl: Flow<Result<String?>> = _boxBaseUrlFlow.asStateFlow()

        fun emitBoxBaseUrl(url: String?) {
            _boxBaseUrlFlow.value = Result.success(url)
        }

        override suspend fun setOnboardingCompleted(completed: Boolean): Result<Unit> {
            _onboardingFlow.value = Result.success(completed)
            return Result.success(Unit)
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
    }

    private class FakeHealthRepository : HealthRepository {
        var probeResult: Result<BoxHealth> = Result.success(
            BoxHealth(
                status = "ok",
                api = "ok",
                database = "ok",
                dnsEngine = "ok",
                activitySync = "ok",
                filteringEnabled = true
            )
        )
        var lastProbedUrl: String? = null
        var filteringEnabled: Boolean = true
        var setFilteringResult: Result<Boolean>? = null
        var pausedUntil: String? = null
        var pauseResult: Result<FilteringState>? = null
        var resumeResult: Result<FilteringState>? = null

        override suspend fun probeHealth(candidateBaseUrl: String): Result<BoxHealth> {
            lastProbedUrl = candidateBaseUrl
            return probeResult
        }

        override suspend fun getFilteringStatus(): Result<Boolean> = Result.success(filteringEnabled)

        override suspend fun setFilteringStatus(enabled: Boolean): Result<Boolean> {
            setFilteringResult?.let { return it }
            filteringEnabled = enabled
            // Mirrors the box: enabling filtering clears any pending pause.
            if (enabled) pausedUntil = null
            return Result.success(enabled)
        }

        override suspend fun getFilteringState(): Result<FilteringState> =
            Result.success(FilteringState(filteringEnabled, pausedUntil))

        override suspend fun pauseFiltering(durationMinutes: Int): Result<FilteringState> {
            pauseResult?.let { return it }
            filteringEnabled = false
            pausedUntil = "2026-10-27T11:30:00Z"
            return Result.success(FilteringState(false, pausedUntil))
        }

        override suspend fun resumeFiltering(): Result<FilteringState> {
            resumeResult?.let { return it }
            filteringEnabled = true
            pausedUntil = null
            return Result.success(FilteringState(true, null))
        }

        override suspend fun getSystemInfo(): Result<BoxSystemInfo> = Result.success(
            BoxSystemInfo(
                boxName = "NetNest One",
                lanIp = "192.168.0.10",
                dnsPort = 53,
                dnsEngineVersion = "0.107.52",
                dnsLatencyMs = 7,
                filtering = FilteringState(filteringEnabled, pausedUntil),
                boxModel = "NetNest One",
                firmwareVersion = "1.0.0"
            )
        )

        override suspend fun factoryReset(): Result<Unit> = Result.success(Unit)
    }

    private class FakeCloudAuthRepository : CloudAuthRepository {
        private val _userFlow = MutableStateFlow<CloudUser?>(null)
        override val currentUser: Flow<CloudUser?> = _userFlow.asStateFlow()

        var shouldSignOutFail = false

        fun emitUser(user: CloudUser?) {
            _userFlow.value = user
        }

        override suspend fun signInWithEmail(email: String, password: String): Result<CloudUser> =
            Result.success(CloudUser("1", email, "User"))

        override suspend fun signUpWithEmail(email: String, password: String, displayName: String?): Result<CloudUser> =
            Result.success(CloudUser("1", email, displayName ?: "User"))

        override suspend fun signInWithGoogle(idToken: String): Result<CloudUser> =
            Result.success(CloudUser("1", "google@test.com", "Google User"))

        override suspend fun signOut(): Result<Unit> {
            return if (shouldSignOutFail) {
                Result.failure(Exception("Sign out network error"))
            } else {
                _userFlow.value = null
                Result.success(Unit)
            }
        }

        override suspend fun getAccessToken(forceRefresh: Boolean): Result<String> = Result.success("token")

        override suspend fun sendPasswordResetEmail(email: String): Result<Unit> = Result.success(Unit)

        override suspend fun sendEmailVerification(): Result<Unit> = Result.success(Unit)

        override suspend fun updateProfile(displayName: String?, photoUrl: String?): Result<CloudUser> {
            val current = _userFlow.value ?: CloudUser("1", "user@test.com", "User")
            val updated = current.copy(displayName = displayName, avatarUrl = photoUrl)
            _userFlow.value = updated
            return Result.success(updated)
        }

        override suspend fun reloadUser(): Result<CloudUser> =
            Result.success(_userFlow.value ?: CloudUser("1", "user@test.com", "User"))
    }

    private class FakeAuthRepository : AuthRepository {
        var logoutCalled = false
        val expiredEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
        override val sessionExpiredEvents: Flow<Unit> = expiredEvents
        var shouldLoginFail: Boolean = false
        var loginFailureException: Exception? = null

        private val _sessionStatus = MutableStateFlow<LocalAdminSessionStatus>(LocalAdminSessionStatus.Unauthenticated)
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

        override suspend fun changePassword(currentPassword: String, newPassword: String): Result<Unit> =
            Result.success(Unit)

        override suspend fun getCurrentAdmin(): Result<LocalAdminUser> =
            Result.success(LocalAdminUser(id = 1, username = "admin"))

        override suspend fun logout() {
            logoutCalled = true
        }
    }

    private class FakeScheduleRepository : ScheduleRepository {
        private val _schedulesFlow = MutableStateFlow<List<Schedule>>(emptyList())
        override fun observeSchedules(): Flow<List<Schedule>> = _schedulesFlow.asStateFlow()
        override fun observeSchedule(id: Int): Flow<Schedule?> = _schedulesFlow.map { it.find { s -> s.id == id } }
        fun emitSchedules(list: List<Schedule>) {
            _schedulesFlow.value = list
        }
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
        ): Result<Schedule> = Result.failure(NotImplementedError())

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
        ): Result<Schedule> = Result.failure(NotImplementedError())

        var lastToggledId: Int? = null
        var lastToggledEnabled: Boolean? = null
        var lastPausedId: Int? = null
        var lastPauseDuration: Int? = null
        var lastResumedId: Int? = null

        override suspend fun toggleSchedule(id: Int, enabled: Boolean): Result<Schedule> {
            lastToggledId = id
            lastToggledEnabled = enabled
            val existing = _schedulesFlow.value.find { it.id == id }
            return if (existing != null) {
                val updated = existing.copy(enabled = enabled)
                _schedulesFlow.value = _schedulesFlow.value.map { if (it.id == id) updated else it }
                Result.success(updated)
            } else {
                Result.failure(NoSuchElementException("Schedule $id not found"))
            }
        }
        override suspend fun pauseSchedule(id: Int, durationMinutes: Int): Result<Schedule> {
            lastPausedId = id
            lastPauseDuration = durationMinutes
            val existing = _schedulesFlow.value.find { it.id == id }
            return if (existing != null) {
                val updated = existing.copy(pausedUntil = System.currentTimeMillis() + durationMinutes * 60_000L)
                _schedulesFlow.value = _schedulesFlow.value.map { if (it.id == id) updated else it }
                Result.success(updated)
            } else {
                Result.failure(NoSuchElementException("Schedule $id not found"))
            }
        }

        override suspend fun resumeSchedule(id: Int): Result<Schedule> {
            lastResumedId = id
            val existing = _schedulesFlow.value.find { it.id == id }
            return if (existing != null) {
                val updated = existing.copy(pausedUntil = null)
                _schedulesFlow.value = _schedulesFlow.value.map { if (it.id == id) updated else it }
                Result.success(updated)
            } else {
                Result.failure(NoSuchElementException("Schedule $id not found"))
            }
        }
        override suspend fun deleteSchedule(id: Int): Result<Unit> = Result.success(Unit)
    }

    private class FakeDeviceRepository : DeviceRepository {
        private val _devicesFlow = MutableStateFlow<List<Device>>(emptyList())
        val updatedDeviceCalls = mutableListOf<Pair<Int, Int?>>()
        var syncCallCount = 0
        var discoverCallCount = 0
        var syncResult: Result<Unit> = Result.success(Unit)
        override fun observeDevices(): Flow<List<Device>> = _devicesFlow.asStateFlow()
        fun emitDevices(list: List<Device>) {
            _devicesFlow.value = list
        }
        override suspend fun syncDevices(): Result<Unit> {
            syncCallCount++
            return syncResult
        }
        override suspend fun discoverDevices(): Result<Unit> {
            discoverCallCount++
            syncCallCount++
            return syncResult
        }
        override suspend fun addDevice(device: Device): Result<Unit> = Result.success(Unit)
        override suspend fun updateDevice(
            id: Int,
            name: String?,
            customName: String?,
            profileId: Int?,
            overridePolicyId: Int?,
            enabled: Boolean?
        ): Result<Device> {
            updatedDeviceCalls.add(id to profileId)
            val existing = _devicesFlow.value.find { it.id == id }
            return if (existing != null) {
                val updated = existing.copy(profileId = profileId)
                Result.success(updated)
            } else {
                Result.failure(NoSuchElementException("Device $id not found"))
            }
        }
        override suspend fun deleteDevice(id: Int): Result<Unit> = Result.success(Unit)
    }

    private class FakeActivityRepository : ActivityRepository {
        var summaryResult: Result<ActivitySummary> = Result.success(
            ActivitySummary(
                totalQueries = 1500,
                blockedQueries = 150,
                allowedQueries = 1350
            )
        )
        var eventsResult: Result<List<ActivityEvent>> = Result.success(emptyList())

        override suspend fun getActivityEvents(
            skip: Int,
            limit: Int,
            deviceId: Long?,
            profileId: Long?,
            action: QueryAction?,
            category: String?,
            startTime: String?,
            endTime: String?
        ): Result<List<ActivityEvent>> = eventsResult

        override suspend fun getActivitySummary(
            deviceId: Long?,
            profileId: Long?,
            startTime: String?,
            endTime: String?
        ): Result<ActivitySummary> = summaryResult

        override suspend fun clearActivity(
            deviceId: Long?,
            profileId: Long?,
            action: QueryAction?
        ): Result<Int> = Result.success(0)

        private val trafficFlow = MutableStateFlow<TrafficSeries?>(null)
        var refreshResult: Result<TrafficSeries>? = null
        var refreshCallCount = 0
        var lastRefreshRange: TrafficRange? = null
        var lastRefreshTimezone: String? = null

        fun emitTraffic(series: TrafficSeries?) {
            trafficFlow.value = series
        }

        override fun observeTrafficSeries(range: TrafficRange): Flow<TrafficSeries?> =
            trafficFlow.asStateFlow()

        override suspend fun refreshTrafficSeries(
            range: TrafficRange,
            timezone: String
        ): Result<TrafficSeries> {
            refreshCallCount++
            lastRefreshRange = range
            lastRefreshTimezone = timezone
            refreshResult?.let { return it }
            // A healthy box with no queries yet is a success, not an error.
            val current = trafficFlow.value ?: emptySeries(range)
            emitTraffic(current)
            return Result.success(current)
        }

        private fun emptySeries(range: TrafficRange) = TrafficSeries(
            range = range,
            bucket = range.defaultBucket,
            timezone = "Asia/Dhaka",
            generatedAtMillis = System.currentTimeMillis(),
            totals = TrafficTotals(),
            buckets = emptyList()
        )
    }

    private class FakePolicyRepository : PolicyRepository {
        private val _policiesFlow = MutableStateFlow<List<Policy>>(emptyList())
        override fun observePolicies(): Flow<List<Policy>> = _policiesFlow.asStateFlow()
        override fun observePolicy(id: Int): Flow<Policy?> =
            _policiesFlow.map { policies -> policies.find { it.id == id } }

        fun emitPolicies(policies: List<Policy>) {
            _policiesFlow.value = policies
        }

        override suspend fun syncPolicies(): Result<Unit> = Result.success(Unit)

        override suspend fun createPolicy(
            name: String,
            safeSearch: Boolean,
            safeBrowsing: Boolean,
            parentalControl: Boolean,
            rules: List<com.vibedevs3.netnest.domain.policy.model.PolicyRule>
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

        override suspend fun addRule(
            policyId: Int,
            type: String,
            target: String,
            action: String
        ): Result<com.vibedevs3.netnest.domain.policy.model.PolicyRule> =
            Result.failure(NotImplementedError())

        override suspend fun deleteRule(ruleId: Int): Result<Unit> = Result.success(Unit)
    }

    private class FakeChildProfileRepository : ProfileRepository {
        private val _profilesFlow = MutableStateFlow<List<Profile>>(emptyList())
        val createdProfiles = mutableListOf<Profile>()
        var createProfileResult: Result<Profile>? = null
        override fun observeProfiles(): Flow<List<Profile>> = _profilesFlow.asStateFlow()
        override fun observeProfile(id: Int): Flow<Profile?> = _profilesFlow.map { it.find { p -> p.id == id } }
        fun emitProfiles(list: List<Profile>) {
            _profilesFlow.value = list
        }
        override suspend fun syncProfiles(): Result<Unit> = Result.success(Unit)
        override suspend fun createProfile(
            name: String,
            description: String?,
            enabled: Boolean,
            policyId: Int?
        ): Result<Profile> {
            val res = createProfileResult ?: Result.success(
                Profile(
                    id = createdProfiles.size + 1,
                    name = name,
                    description = description,
                    enabled = enabled,
                    policyId = policyId,
                    createdAt = "2026-10-28T00:00:00Z",
                    updatedAt = "2026-10-28T00:00:00Z"
                )
            )
            if (res.isSuccess) {
                val created = res.getOrThrow()
                createdProfiles.add(created)
                _profilesFlow.value = _profilesFlow.value + created
            }
            return res
        }

        override suspend fun updateProfile(
            id: Int,
            name: String?,
            description: String?,
            enabled: Boolean?,
            policyId: Int?
        ): Result<Profile> = Result.failure(NotImplementedError())

        override suspend fun deleteProfile(id: Int): Result<Unit> = Result.success(Unit)
    }

    @Test
    fun `observing active schedule updates schedule active state in UI state`() = runTest(testDispatcher) {
        val schedule = Schedule(
            id = 1,
            name = "Active Downtime",
            policyId = 1,
            days = "0,1,2,3,4,5,6",
            startTime = "00:00",
            endTime = "23:59",
            timezone = "UTC",
            enabled = true
        )
        fakeScheduleRepo.emitSchedules(listOf(schedule))

        viewModel = createViewModel()
        testScheduler.advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertTrue(state.isScheduleActive)
            assertEquals("Active Downtime", state.activeScheduleName)
            assertEquals("11:59 PM", state.activeScheduleEndTime)
            assertFalse(state.isSchedulePaused)
        }
    }

    @Test
    fun `observing paused schedule updates schedule paused state in UI state`() = runTest(testDispatcher) {
        val now = System.currentTimeMillis()
        val schedule = Schedule(
            id = 2,
            name = "Bedtime Downtime",
            policyId = 1,
            days = "0,1,2,3,4,5,6",
            startTime = "00:00",
            endTime = "23:59",
            timezone = "UTC",
            enabled = true,
            pausedUntil = now + 1800_000L
        )
        fakeScheduleRepo.emitSchedules(listOf(schedule))

        viewModel = createViewModel()
        testScheduler.advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertTrue(state.isSchedulePaused)
            assertNotNull(state.schedulePausedUntil)
            assertFalse(state.isScheduleActive)
        }
    }

    @Test
    fun `observing devices updates total and protected device counts in UI state`() = runTest(testDispatcher) {
        val deviceList = listOf(
            Device(id = 1, name = "Child Phone", ipAddress = "192.168.1.101", networkIdentifier = "00:11:22:33:44:55", profileId = 1, overridePolicyId = null, enabled = true, lastSeen = null, createdAt = "", updatedAt = ""),
            Device(id = 2, name = "Guest Laptop", ipAddress = "192.168.1.102", networkIdentifier = "00:11:22:33:44:56", profileId = null, overridePolicyId = null, enabled = false, lastSeen = null, createdAt = "", updatedAt = ""),
            Device(id = 3, name = "Family TV", ipAddress = "192.168.1.103", networkIdentifier = "00:11:22:33:44:57", profileId = 2, overridePolicyId = null, enabled = true, lastSeen = null, createdAt = "", updatedAt = "")
        )
        fakeDeviceRepo.emitDevices(deviceList)

        viewModel = createViewModel()
        testScheduler.advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertEquals(3, state.totalDevicesCount)
            assertEquals(2, state.protectedDevicesCount)
        }
    }

    @Test
    fun `box reachability triggers activity summary fetch and updates query metrics`() = runTest(testDispatcher) {
        fakeAppSettingsRepo.emitBoxBaseUrl("http://192.168.1.100:8000")
        fakeActivityRepo.summaryResult = Result.success(
            ActivitySummary(
                totalQueries = 2000,
                blockedQueries = 400,
                allowedQueries = 1600
            )
        )

        viewModel = createViewModel()
        testScheduler.advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertTrue(state.isBoxReachable)
            assertEquals(2000L, state.totalQueriesToday)
            assertEquals(400L, state.blockedQueriesToday)
            assertEquals(20, state.blockRatePercentage)
        }
    }

    @Test
    fun `observing child profiles and devices maps to familyGlance UI models and unassigned count`() = runTest(testDispatcher) {
        val fakeChildRepo = FakeChildProfileRepository()
        val observeProfiles = ObserveProfilesUseCase(fakeChildRepo)

        val profileList = listOf(
            Profile(id = 1, name = "Alice", description = null, enabled = true, policyId = 10, createdAt = "", updatedAt = ""),
            Profile(id = 2, name = "Bob", description = null, enabled = false, policyId = null, createdAt = "", updatedAt = "")
        )
        fakeChildRepo.emitProfiles(profileList)

        val deviceList = listOf(
            Device(id = 1, name = "Alice Phone", ipAddress = "192.168.1.50", networkIdentifier = "aa:bb:cc:dd:ee:01", profileId = 1, overridePolicyId = null, enabled = true, lastSeen = null, createdAt = "", updatedAt = ""),
            Device(id = 2, name = "Alice Tablet", ipAddress = "192.168.1.51", networkIdentifier = "aa:bb:cc:dd:ee:02", profileId = 1, overridePolicyId = null, enabled = true, lastSeen = null, createdAt = "", updatedAt = ""),
            Device(id = 3, name = "Living Room TV", ipAddress = "192.168.1.52", networkIdentifier = "aa:bb:cc:dd:ee:03", profileId = null, overridePolicyId = null, enabled = true, lastSeen = null, createdAt = "", updatedAt = "")
        )
        fakeDeviceRepo.emitDevices(deviceList)

        viewModel = createViewModel(observeProfilesUseCase = observeProfiles)
        testScheduler.advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertEquals(2, state.familyGlance.size)
            assertEquals("Alice", state.familyGlance[0].name)
            assertEquals("AL", state.familyGlance[0].initials)
            assertEquals(2, state.familyGlance[0].assignedDeviceCount)
            assertTrue(state.familyGlance[0].isProtected)

            assertEquals("Bob", state.familyGlance[1].name)
            assertEquals("BO", state.familyGlance[1].initials)
            assertEquals(0, state.familyGlance[1].assignedDeviceCount)
            assertFalse(state.familyGlance[1].isProtected)

            assertEquals(1, state.unassignedDevicesCount)
        }
    }

    @Test
    fun `box reachability fetches recent blocked threats and populates UI state`() = runTest(testDispatcher) {
        val getEventsUseCase = GetActivityEventsUseCase(fakeActivityRepo)
        fakeAppSettingsRepo.emitBoxBaseUrl("http://192.168.1.100:8000")

        val threatEvents = listOf(
            ActivityEvent(
                id = 101,
                timestamp = "2026-10-17T20:30:00Z",
                clientIp = "192.168.1.50",
                domain = "malicious-tracker.com",
                action = QueryAction.BLOCK,
                ruleSource = "AdGuard",
                category = "Trackers"
            )
        )
        fakeActivityRepo.eventsResult = Result.success(threatEvents)

        viewModel = createViewModel(getActivityEventsUseCase = getEventsUseCase)
        testScheduler.advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertEquals(1, state.recentBlockedThreats.size)
            assertEquals("malicious-tracker.com", state.recentBlockedThreats[0].domain)
            assertEquals("Trackers", state.recentBlockedThreats[0].category)
            assertNotNull(state.recentBlockedThreats[0].formattedTime)
        }
    }

    @Test
    fun `observeSchedules maps isCrossMidnight targetSummary and bedtime status for M3 Expressive card`() = runTest(testDispatcher) {
        val schedule = Schedule(
            id = 42,
            name = "Bedtime Routine",
            policyId = 1,
            days = "0,1,2,3,4,5,6",
            startTime = "00:00",
            endTime = "00:00",
            timezone = "UTC",
            enabled = true
        )
        fakeScheduleRepo.emitSchedules(listOf(schedule))

        viewModel = createViewModel()
        testScheduler.advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertEquals(1, state.activeSchedules.size)
            val item = state.activeSchedules[0]
            assertEquals(42, item.id)
            assertEquals("Bedtime Routine", item.name)
            assertTrue(item.isCrossMidnight)
            assertTrue(item.isBedtime)
            assertTrue(item.isEnabled)
            assertEquals("All devices", item.targetSummary)
        }
    }

    @Test
    fun `toggleSchedule invokes toggleScheduleUseCase and updates schedule state`() = runTest(testDispatcher) {
        val schedule = Schedule(
            id = 7,
            name = "Homework Focus",
            policyId = 2,
            days = "0,1,2,3,4,5,6",
            startTime = "00:00",
            endTime = "00:00",
            timezone = "UTC",
            enabled = true
        )
        fakeScheduleRepo.emitSchedules(listOf(schedule))
        val toggleUseCase = com.vibedevs3.netnest.domain.schedule.usecase.ToggleScheduleUseCase(fakeScheduleRepo)

        viewModel = createViewModel(toggleScheduleUseCase = toggleUseCase)
        testScheduler.advanceUntilIdle()

        viewModel.toggleSchedule(scheduleId = 7, enabled = false)
        testScheduler.advanceUntilIdle()

        assertEquals(7, fakeScheduleRepo.lastToggledId)
        assertEquals(false, fakeScheduleRepo.lastToggledEnabled)

        viewModel.uiState.test {
            val state = awaitItem()
            // When disabled, the schedule is no longer currently active
            assertTrue(state.activeSchedules.none { it.id == 7 })
        }
    }

    @Test
    fun `recent DNS requests maps blocked and allowed events with resolved device names`() = runTest(testDispatcher) {
        val getEventsUseCase = GetActivityEventsUseCase(fakeActivityRepo)
        fakeAppSettingsRepo.emitBoxBaseUrl("http://192.168.1.100:8000")

        fakeDeviceRepo.emitDevices(
            listOf(
                Device(
                    id = 15,
                    name = "Emma's Tablet",
                    ipAddress = "192.168.1.55",
                    networkIdentifier = "AA:BB:CC:DD:EE:FF",
                    profileId = null,
                    overridePolicyId = null,
                    enabled = true,
                    lastSeen = "2026-10-27T19:00:00Z",
                    createdAt = "2026-10-27T19:00:00Z",
                    updatedAt = "2026-10-27T19:00:00Z"
                )
            )
        )

        val events = listOf(
            ActivityEvent(
                id = 201,
                timestamp = "2026-10-27T19:00:00Z",
                deviceId = 15L,
                clientIp = "192.168.1.55",
                domain = "tiktok.com",
                action = QueryAction.BLOCK,
                category = "Social Media"
            ),
            ActivityEvent(
                id = 202,
                timestamp = "2026-10-27T19:05:00Z",
                deviceId = 15L,
                clientIp = "192.168.1.55",
                domain = "khanacademy.org",
                action = QueryAction.ALLOW,
                category = "Education"
            )
        )
        fakeActivityRepo.eventsResult = Result.success(events)

        viewModel = createViewModel(getActivityEventsUseCase = getEventsUseCase)
        testScheduler.advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertEquals(2, state.recentDnsRequests.size)

            val blockedReq = state.recentDnsRequests[0]
            assertEquals("tiktok.com", blockedReq.domain)
            assertTrue(blockedReq.isBlocked)
            assertEquals("Emma's Tablet", blockedReq.clientOrProfile)
            assertEquals("Social Media", blockedReq.categoryOrRule)

            val allowedReq = state.recentDnsRequests[1]
            assertEquals("khanacademy.org", allowedReq.domain)
            assertFalse(allowedReq.isBlocked)
            assertEquals("Emma's Tablet", allowedReq.clientOrProfile)
            assertEquals("Education", allowedReq.categoryOrRule)
        }
    }

    @Test
    fun `activity summary updates filtering efficacy text`() = runTest(testDispatcher) {
        fakeAppSettingsRepo.emitBoxBaseUrl("http://192.168.1.100:8000")
        fakeActivityRepo.summaryResult = Result.success(
            ActivitySummary(
                totalQueries = 2000,
                blockedQueries = 40,
                allowedQueries = 1960
            )
        )

        viewModel = createViewModel()
        testScheduler.advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertEquals(2000L, state.totalQueriesToday)
            assertEquals(40L, state.blockedQueriesToday)
            assertEquals("98.0%", state.filteringEfficacyText)
        }
    }

    // ──────────────────────────────────────────────────────────────────────
    // Regression tests: Bug 1 – Device sync & live update; Bug 2 – Profile creation & device assignment
    // ──────────────────────────────────────────────────────────────────────

    @Test
    fun `onOpenAddChildProfile triggers device sync and populates assignable devices`() = runTest(testDispatcher) {
        configureBoxReady()
        val devices = listOf(
            Device(
                id = 99, name = "Living Room TV", ipAddress = "192.168.1.99",
                networkIdentifier = "FF:FF:FF:FF:FF:FF",
                profileId = null, overridePolicyId = null, enabled = true,
                deviceCategory = "tv",
                lastSeen = null, createdAt = "", updatedAt = ""
            )
        )
        fakeDeviceRepo.emitDevices(devices)

        viewModel = createViewModel()
        testScheduler.advanceUntilIdle()

        viewModel.onOpenAddChildProfile()
        testScheduler.advanceUntilIdle()

        // Verifies direct box discovery was triggered
        assertTrue(fakeDeviceRepo.syncCallCount > 0)
        assertTrue(fakeDeviceRepo.discoverCallCount > 0)

        viewModel.uiState.test {
            val state = awaitItem()
            assertTrue(state.showAddChildProfileSheet)
            assertFalse(state.isSyncingDevices)
            assertEquals(1, state.assignableDevices.size)
            assertEquals("Living Room TV", state.assignableDevices[0].name)
            assertEquals("tv", state.assignableDevices[0].category)
        }
    }

    @Test
    fun `refreshAssignableDevices performs direct box discovery and resets isSyncingDevices`() = runTest(testDispatcher) {
        configureBoxReady()
        viewModel = createViewModel()
        testScheduler.advanceUntilIdle()

        viewModel.onOpenAddChildProfile()
        testScheduler.advanceUntilIdle()
        val initialDiscoverCount = fakeDeviceRepo.discoverCallCount

        // Parent triggers live refresh from the NetNest Box
        viewModel.refreshAssignableDevices()
        testScheduler.advanceUntilIdle()

        assertTrue(fakeDeviceRepo.discoverCallCount > initialDiscoverCount)
        assertFalse(viewModel.uiState.value.isSyncingDevices)
    }

    @Test
    fun `onDismissAddChildProfile resets isSyncingDevices to false`() = runTest(testDispatcher) {
        viewModel = createViewModel()
        testScheduler.advanceUntilIdle()

        viewModel.onOpenAddChildProfile()
        testScheduler.advanceUntilIdle()

        viewModel.onDismissAddChildProfile()
        testScheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.showAddChildProfileSheet)
        assertFalse(viewModel.uiState.value.isSyncingDevices)
    }

    @Test
    fun `observeDevices dynamically updates assignableDevices when bottom sheet is open`() = runTest(testDispatcher) {
        configureBoxReady()
        viewModel = createViewModel()
        testScheduler.advanceUntilIdle()

        // User opens bottom sheet before devices are loaded
        viewModel.onOpenAddChildProfile()
        testScheduler.advanceUntilIdle()
        assertEquals(0, viewModel.uiState.value.assignableDevices.size)

        // Device sync arrives from Room
        val devices = listOf(
            Device(
                id = 10, name = "Child Phone", ipAddress = "192.168.1.10",
                networkIdentifier = "AA:BB:CC:DD:EE:10",
                profileId = null, overridePolicyId = null, enabled = true,
                deviceCategory = "phone",
                lastSeen = null, createdAt = "", updatedAt = ""
            )
        )
        fakeDeviceRepo.emitDevices(devices)
        testScheduler.advanceUntilIdle()

        // Devices dynamically appear in the open bottom sheet
        viewModel.uiState.test {
            val state = awaitItem()
            assertTrue(state.showAddChildProfileSheet)
            assertEquals(1, state.assignableDevices.size)
            assertEquals("Child Phone", state.assignableDevices[0].name)
        }
    }

    @Test
    fun `onOpenAddChildProfile populates assignable devices and opens bottom sheet`() = runTest(testDispatcher) {
        configureBoxReady()
        val devices = listOf(
            Device(id = 1, name = "iPad Mini", ipAddress = "192.168.1.10", networkIdentifier = "00:11:22:33:44:01", profileId = null, overridePolicyId = null, enabled = true, lastSeen = null, createdAt = "", updatedAt = ""),
            Device(id = 2, name = "Galaxy Tab", ipAddress = "192.168.1.11", networkIdentifier = "00:11:22:33:44:02", profileId = null, overridePolicyId = null, enabled = true, lastSeen = null, createdAt = "", updatedAt = "")
        )
        fakeDeviceRepo.emitDevices(devices)

        viewModel = createViewModel()
        testScheduler.advanceUntilIdle()

        viewModel.onOpenAddChildProfile()

        viewModel.uiState.test {
            val state = awaitItem()
            assertTrue(state.showAddChildProfileSheet)
            assertEquals(2, state.assignableDevices.size)
            assertEquals("iPad Mini", state.assignableDevices[0].name)
            assertFalse(state.assignableDevices[0].isSelected)
            assertEquals("Galaxy Tab", state.assignableDevices[1].name)
            assertFalse(state.assignableDevices[1].isSelected)
        }
    }

    @Test
    fun `toggleDeviceAssignment toggles selection for specified device`() = runTest(testDispatcher) {
        configureBoxReady()
        val devices = listOf(
            Device(id = 10, name = "Nintendo Switch", ipAddress = "192.168.1.20", networkIdentifier = "00:11:22:33:44:10", profileId = null, overridePolicyId = null, enabled = true, lastSeen = null, createdAt = "", updatedAt = "")
        )
        fakeDeviceRepo.emitDevices(devices)

        viewModel = createViewModel()
        testScheduler.advanceUntilIdle()

        viewModel.onOpenAddChildProfile()
        viewModel.toggleDeviceAssignment(10)

        viewModel.uiState.test {
            val state = awaitItem()
            assertTrue(state.assignableDevices.first { it.id == 10 }.isSelected)
        }

        viewModel.toggleDeviceAssignment(10)
        viewModel.uiState.test {
            val state = awaitItem()
            assertFalse(state.assignableDevices.first { it.id == 10 }.isSelected)
        }
    }

    @Test
    fun `onDismissAddChildProfile closes sheet and resets device selections`() = runTest(testDispatcher) {
        configureBoxReady()
        val devices = listOf(
            Device(id = 5, name = "Pixel 8", ipAddress = "192.168.1.30", networkIdentifier = "00:11:22:33:44:05", profileId = null, overridePolicyId = null, enabled = true, lastSeen = null, createdAt = "", updatedAt = "")
        )
        fakeDeviceRepo.emitDevices(devices)

        viewModel = createViewModel()
        testScheduler.advanceUntilIdle()

        viewModel.onOpenAddChildProfile()
        viewModel.toggleDeviceAssignment(5)
        viewModel.onDismissAddChildProfile()

        viewModel.uiState.test {
            val state = awaitItem()
            assertFalse(state.showAddChildProfileSheet)
            assertFalse(state.assignableDevices.first { it.id == 5 }.isSelected)
        }
    }

    @Test
    fun `onOpenAddChildProfile when box is unconfigured leaves assignableDevices empty and syncing false`() = runTest(testDispatcher) {
        fakeAppSettingsRepo.emitBoxBaseUrl(null)
        val devices = listOf(
            Device(id = 1, name = "Phone", ipAddress = "192.168.1.10", networkIdentifier = "00:11:22:33:44:01", profileId = null, overridePolicyId = null, enabled = true, lastSeen = null, createdAt = "", updatedAt = "")
        )
        fakeDeviceRepo.emitDevices(devices)

        viewModel = createViewModel()
        testScheduler.advanceUntilIdle()

        viewModel.onOpenAddChildProfile()
        testScheduler.advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertTrue(state.showAddChildProfileSheet)
            assertFalse(state.isBoxConfigured)
            assertFalse(state.isSyncingDevices)
            assertTrue(state.assignableDevices.isEmpty())
        }
    }

    @Test
    fun `onOpenAddChildProfile when box is offline leaves assignableDevices empty`() = runTest(testDispatcher) {
        fakeAppSettingsRepo.emitBoxBaseUrl("http://192.168.1.100:8000")
        fakeHealthRepo.probeResult = Result.failure(Exception("Connection timeout"))
        fakeDeviceRepo.syncResult = Result.failure(Exception("Connection timeout"))
        val devices = listOf(
            Device(id = 1, name = "Phone", ipAddress = "192.168.1.10", networkIdentifier = "00:11:22:33:44:01", profileId = null, overridePolicyId = null, enabled = true, lastSeen = null, createdAt = "", updatedAt = "")
        )
        fakeDeviceRepo.emitDevices(devices)

        viewModel = createViewModel()
        testScheduler.advanceUntilIdle()

        viewModel.onOpenAddChildProfile()
        testScheduler.advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertTrue(state.showAddChildProfileSheet)
            assertTrue(state.isBoxConfigured)
            assertFalse(state.isBoxReachable)
            assertTrue(state.assignableDevices.isEmpty())
        }
    }

    @Test
    fun `refreshAssignableDevices when sync fails sets isBoxReachable false and empties assignableDevices`() = runTest(testDispatcher) {
        configureBoxReady()
        val devices = listOf(
            Device(id = 1, name = "Phone", ipAddress = "192.168.1.10", networkIdentifier = "00:11:22:33:44:01", profileId = null, overridePolicyId = null, enabled = true, lastSeen = null, createdAt = "", updatedAt = "")
        )
        fakeDeviceRepo.emitDevices(devices)

        viewModel = createViewModel()
        testScheduler.advanceUntilIdle()

        viewModel.onOpenAddChildProfile()
        testScheduler.advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.assignableDevices.size)

        // Box loses connectivity during refresh
        fakeDeviceRepo.syncResult = Result.failure(Exception("Network unreachable"))
        viewModel.refreshAssignableDevices()
        testScheduler.advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertFalse(state.isSyncingDevices)
            assertFalse(state.isBoxReachable)
            assertTrue(state.assignableDevices.isEmpty())
        }
    }

    @Test
    fun `createChildProfile creates profile and updates assigned devices on success`() = runTest(testDispatcher) {
        val fakeChildRepo = FakeChildProfileRepository()
        val createProfileUseCase = CreateProfileUseCase(fakeChildRepo)
        val updateDeviceUseCase = UpdateDeviceUseCase(fakeDeviceRepo)

        val devices = listOf(
            Device(id = 101, name = "Child Laptop", ipAddress = "192.168.1.40", networkIdentifier = "00:11:22:33:44:40", profileId = null, overridePolicyId = null, enabled = true, lastSeen = null, createdAt = "", updatedAt = ""),
            Device(id = 102, name = "Child Tablet", ipAddress = "192.168.1.41", networkIdentifier = "00:11:22:33:44:41", profileId = null, overridePolicyId = null, enabled = true, lastSeen = null, createdAt = "", updatedAt = "")
        )
        fakeDeviceRepo.emitDevices(devices)

        viewModel = createViewModel(
            createProfileUseCase = createProfileUseCase,
            updateDeviceUseCase = updateDeviceUseCase
        )
        testScheduler.advanceUntilIdle()

        var successCallbackCalled = false
        viewModel.onOpenAddChildProfile()
        viewModel.createChildProfile(
            name = "Maya",
            ageStage = "Kid (6-12)",
            selectedDeviceIds = listOf(101, 102),
            onSuccess = { successCallbackCalled = true }
        )
        testScheduler.advanceUntilIdle()

        assertTrue(successCallbackCalled)
        assertEquals(1, fakeChildRepo.createdProfiles.size)
        val created = fakeChildRepo.createdProfiles[0]
        assertEquals("Maya", created.name)
        assertTrue(created.description?.contains("Kid (6-12)") == true)

        assertEquals(2, fakeDeviceRepo.updatedDeviceCalls.size)
        assertEquals(101 to created.id, fakeDeviceRepo.updatedDeviceCalls[0])
        assertEquals(102 to created.id, fakeDeviceRepo.updatedDeviceCalls[1])

        viewModel.uiState.test {
            val state = awaitItem()
            assertFalse(state.showAddChildProfileSheet)
            assertFalse(state.isCreatingProfile)
        }
    }

    @Test
    fun `createChildProfile sets errorMessage when profile creation fails`() = runTest(testDispatcher) {
        val fakeChildRepo = FakeChildProfileRepository()
        fakeChildRepo.createProfileResult = Result.failure(RuntimeException("Server connection timeout"))
        val createProfileUseCase = CreateProfileUseCase(fakeChildRepo)
        val updateDeviceUseCase = UpdateDeviceUseCase(fakeDeviceRepo)

        viewModel = createViewModel(
            createProfileUseCase = createProfileUseCase,
            updateDeviceUseCase = updateDeviceUseCase
        )
        testScheduler.advanceUntilIdle()

        var successCallbackCalled = false
        viewModel.onOpenAddChildProfile()
        viewModel.createChildProfile(
            name = "Liam",
            ageStage = "Toddler (0-5)",
            selectedDeviceIds = emptyList(),
            onSuccess = { successCallbackCalled = true }
        )
        testScheduler.advanceUntilIdle()

        assertFalse(successCallbackCalled)
        viewModel.uiState.test {
            val state = awaitItem()
            assertFalse(state.isCreatingProfile)
            assertNotNull(state.errorMessage)
            assertTrue(state.errorMessage?.contains("Server connection timeout") == true)
        }
    }

    @Test
    fun `createChildProfile encodes avatarKey into description`() = runTest(testDispatcher) {
        val fakeChildRepo = FakeChildProfileRepository()
        val createProfileUseCase = CreateProfileUseCase(fakeChildRepo)
        val viewModel = createViewModel(createProfileUseCase = createProfileUseCase)
        testScheduler.advanceUntilIdle()

        var successCalled = false
        viewModel.createChildProfile(
            name = "Eshan",
            ageStage = "Teen (13-17)",
            selectedDeviceIds = emptyList(),
            avatarKey = "avatar:42",
            onSuccess = { successCalled = true }
        )
        testScheduler.advanceUntilIdle()

        assertTrue(successCalled)
        val created = fakeChildRepo.createdProfiles.last()
        assertEquals("avatar:42|Teen (13-17)", created.description)
    }

    @Test
    fun `selectAllUnassignedDevices and clearDeviceAssignments modify assignableDevices accurately`() = runTest(testDispatcher) {
        configureBoxReady()
        val fakeChildRepo = FakeChildProfileRepository()
        val observeProfiles = ObserveProfilesUseCase(fakeChildRepo)
        val profileList = listOf(
            Profile(id = 10, name = "Sibling", description = null, enabled = true, policyId = null, createdAt = "", updatedAt = "")
        )
        fakeChildRepo.emitProfiles(profileList)

        val devices = listOf(
            Device(id = 1, name = "Unassigned 1", ipAddress = "192.168.1.51", networkIdentifier = "00:11:22:33:44:51", profileId = null, overridePolicyId = null, enabled = true, lastSeen = null, createdAt = "", updatedAt = ""),
            Device(id = 2, name = "Assigned 2", ipAddress = "192.168.1.52", networkIdentifier = "00:11:22:33:44:52", profileId = 10, overridePolicyId = null, enabled = true, lastSeen = null, createdAt = "", updatedAt = ""),
            Device(id = 3, name = "Unassigned 3", ipAddress = "192.168.1.53", networkIdentifier = "00:11:22:33:44:53", profileId = null, overridePolicyId = null, enabled = true, lastSeen = null, createdAt = "", updatedAt = "")
        )
        fakeDeviceRepo.emitDevices(devices)
        val viewModel = createViewModel(observeProfilesUseCase = observeProfiles)
        testScheduler.advanceUntilIdle()

        viewModel.onOpenAddChildProfile()
        testScheduler.advanceUntilIdle()

        viewModel.selectAllUnassignedDevices()
        val selectedState = viewModel.uiState.value.assignableDevices
        assertTrue(selectedState.first { it.id == 1 }.isSelected)
        assertFalse(selectedState.first { it.id == 2 }.isSelected)
        assertTrue(selectedState.first { it.id == 3 }.isSelected)

        viewModel.clearDeviceAssignments()
        val clearedState = viewModel.uiState.value.assignableDevices
        assertFalse(clearedState.any { it.isSelected })
    }

    @Test
    fun `unassignedDevicesCount reflects count of devices without assigned profile`() = runTest(testDispatcher) {
        configureBoxReady()
        val devices = listOf(
            Device(id = 1, name = "Unassigned 1", ipAddress = "192.168.1.51", networkIdentifier = "00:11:22:33:44:51", profileId = null, overridePolicyId = null, enabled = true, lastSeen = null, createdAt = "", updatedAt = ""),
            Device(id = 2, name = "Assigned 2", ipAddress = "192.168.1.52", networkIdentifier = "00:11:22:33:44:52", profileId = 10, overridePolicyId = null, enabled = true, lastSeen = null, createdAt = "", updatedAt = ""),
            Device(id = 3, name = "Unassigned 3", ipAddress = "192.168.1.53", networkIdentifier = "00:11:22:33:44:53", profileId = null, overridePolicyId = null, enabled = true, lastSeen = null, createdAt = "", updatedAt = "")
        )
        fakeDeviceRepo.emitDevices(devices)
        viewModel = createViewModel()
        testScheduler.advanceUntilIdle()

        assertEquals(2, viewModel.uiState.value.unassignedDevicesCount)
    }

    @Test
    fun `active schedules surface only enabled schedules and link child profile details`() = runTest(testDispatcher) {
        val fakeChildRepo = FakeChildProfileRepository()
        val observeProfiles = ObserveProfilesUseCase(fakeChildRepo)
        val childProfile = Profile(
            id = 5,
            name = "Maya",
            description = "avatar:12|Kid (6-12)",
            enabled = true,
            policyId = 42,
            createdAt = "",
            updatedAt = ""
        )
        fakeChildRepo.emitProfiles(listOf(childProfile))

        val enabledSchedule = Schedule(
            id = 101,
            name = "Bedtime Downtime",
            policyId = 42,
            days = "0,1,2,3,4",
            startTime = "21:00",
            endTime = "07:00",
            timezone = "UTC",
            enabled = true
        )
        val disabledSchedule = Schedule(
            id = 102,
            name = "Study Hours",
            policyId = 42,
            days = "5,6",
            startTime = "10:00",
            endTime = "12:00",
            timezone = "UTC",
            enabled = false
        )
        fakeScheduleRepo.emitSchedules(listOf(enabledSchedule, disabledSchedule))

        viewModel = createViewModel(observeProfilesUseCase = observeProfiles)
        testScheduler.advanceUntilIdle()

        val active = viewModel.uiState.value.activeSchedules
        assertEquals(1, active.size)
        val item = active.first()
        assertEquals(101, item.id)
        assertEquals("Bedtime Downtime", item.name)
        assertTrue(item.isEnabled)
        assertEquals("Maya", item.childName)
        assertEquals(5, item.childId)
        assertEquals("avatar:12|Kid (6-12)", item.childAvatarUrl)
        assertEquals("Weekdays", item.daysSummary)
        assertEquals(setOf(0, 1, 2, 3, 4), item.activeDaysSet)
    }

    @Test
    fun `grantBonusTime and resumeScheduleProtection invoke respective use cases`() = runTest(testDispatcher) {
        val schedule = Schedule(
            id = 200,
            name = "Homework Block",
            policyId = 1,
            days = "0,1,2,3,4,5,6",
            startTime = "18:00",
            endTime = "20:00",
            timezone = "UTC",
            enabled = true
        )
        fakeScheduleRepo.emitSchedules(listOf(schedule))
        val pauseUseCase = com.vibedevs3.netnest.domain.schedule.usecase.PauseScheduleUseCase(fakeScheduleRepo)
        val resumeUseCase = com.vibedevs3.netnest.domain.schedule.usecase.ResumeScheduleUseCase(fakeScheduleRepo)

        viewModel = createViewModel(
            pauseScheduleUseCase = pauseUseCase,
            resumeScheduleUseCase = resumeUseCase
        )
        testScheduler.advanceUntilIdle()

        viewModel.grantBonusTime(scheduleId = 200, durationMinutes = 30)
        testScheduler.advanceUntilIdle()

        assertEquals(200, fakeScheduleRepo.lastPausedId)
        assertEquals(30, fakeScheduleRepo.lastPauseDuration)

        viewModel.resumeScheduleProtection(scheduleId = 200)
        testScheduler.advanceUntilIdle()

        assertEquals(200, fakeScheduleRepo.lastResumedId)
    }

    @Test
    fun `sessionExpiredEvents triggers isBoxSessionExpired and shows reauth sheet`() = runTest(testDispatcher) {
        viewModel = createViewModel()
        testScheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isBoxSessionExpired)
        assertFalse(viewModel.uiState.value.showReauthPasscodeSheet)

        fakeLocalAuthRepo.expiredEvents.tryEmit(Unit)
        testScheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isBoxSessionExpired)
        assertTrue(viewModel.uiState.value.showReauthPasscodeSheet)
        assertNull(viewModel.uiState.value.reauthError)
    }

    @Test
    fun `reauthenticateBox success clears isBoxSessionExpired and dismisses sheet`() = runTest(testDispatcher) {
        viewModel = createViewModel()
        testScheduler.advanceUntilIdle()

        fakeLocalAuthRepo.expiredEvents.tryEmit(Unit)
        testScheduler.advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isBoxSessionExpired)

        viewModel.reauthenticateBox("correct_passcode")
        testScheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isBoxSessionExpired)
        assertFalse(viewModel.uiState.value.showReauthPasscodeSheet)
        assertNull(viewModel.uiState.value.reauthError)
        assertEquals("Re-authenticated with NetNest Box successfully", viewModel.uiState.value.userMessage)
    }

    @Test
    fun `reauthenticateBox invalid credentials sets error message`() = runTest(testDispatcher) {
        fakeLocalAuthRepo.shouldLoginFail = true
        fakeLocalAuthRepo.loginFailureException = InvalidCredentialsException()

        viewModel = createViewModel()
        testScheduler.advanceUntilIdle()

        fakeLocalAuthRepo.expiredEvents.tryEmit(Unit)
        testScheduler.advanceUntilIdle()

        viewModel.reauthenticateBox("wrong_passcode")
        testScheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isBoxSessionExpired)
        assertTrue(viewModel.uiState.value.showReauthPasscodeSheet)
        assertEquals("Incorrect passcode", viewModel.uiState.value.reauthError)
    }

    @Test
    fun `reauthenticateBox rate limit sets wait 5 minutes message`() = runTest(testDispatcher) {
        fakeLocalAuthRepo.shouldLoginFail = true
        fakeLocalAuthRepo.loginFailureException = RateLimitedException()

        viewModel = createViewModel()
        testScheduler.advanceUntilIdle()

        fakeLocalAuthRepo.expiredEvents.tryEmit(Unit)
        testScheduler.advanceUntilIdle()

        viewModel.reauthenticateBox("wrong_passcode")
        testScheduler.advanceUntilIdle()

        assertEquals("Too many failed attempts. Please wait 5 minutes.", viewModel.uiState.value.reauthError)
    }

    @Test
    fun `dismissReauthPasscodeSheet hides sheet while keeping expired flag true`() = runTest(testDispatcher) {
        viewModel = createViewModel()
        testScheduler.advanceUntilIdle()

        fakeLocalAuthRepo.expiredEvents.tryEmit(Unit)
        testScheduler.advanceUntilIdle()
        assertTrue(viewModel.uiState.value.showReauthPasscodeSheet)

        viewModel.dismissReauthPasscodeSheet()
        testScheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.showReauthPasscodeSheet)
        assertTrue(viewModel.uiState.value.isBoxSessionExpired)

        viewModel.showReauthPasscodeSheet()
        testScheduler.advanceUntilIdle()
        assertTrue(viewModel.uiState.value.showReauthPasscodeSheet)
    }
}
