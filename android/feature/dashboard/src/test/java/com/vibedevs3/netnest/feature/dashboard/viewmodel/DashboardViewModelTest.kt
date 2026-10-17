package com.vibedevs3.netnest.feature.dashboard.viewmodel

import app.cash.turbine.test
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
import com.vibedevs3.netnest.domain.auth.usecase.GetUserProfileUseCase
import com.vibedevs3.netnest.domain.auth.usecase.LogoutLocalAdminUseCase
import com.vibedevs3.netnest.domain.auth.usecase.SyncUserProfileUseCase
import com.vibedevs3.netnest.domain.health.model.BoxHealth
import com.vibedevs3.netnest.domain.health.repository.HealthRepository
import com.vibedevs3.netnest.domain.health.usecase.ProbeBoxHealthUseCase
import com.vibedevs3.netnest.domain.health.usecase.SetFilteringStatusUseCase
import com.vibedevs3.netnest.feature.dashboard.model.BoxProtectionStatus
import com.vibedevs3.netnest.feature.dashboard.model.DashboardTab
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

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var fakeAuthRepo: FakeCloudAuthRepository
    private lateinit var fakeLocalAuthRepo: FakeAuthRepository
    private lateinit var fakeProfileRepo: FakeUserProfileRepository
    private lateinit var fakeAppSettingsRepo: FakeAppSettingsRepository
    private lateinit var fakeHealthRepo: FakeHealthRepository
    private lateinit var getUserProfileUseCase: GetUserProfileUseCase
    private lateinit var syncUserProfileUseCase: SyncUserProfileUseCase
    private lateinit var probeBoxHealthUseCase: ProbeBoxHealthUseCase
    private lateinit var logoutLocalAdminUseCase: LogoutLocalAdminUseCase
    private lateinit var setFilteringStatusUseCase: SetFilteringStatusUseCase
    private lateinit var viewModel: DashboardViewModel

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeAuthRepo = FakeCloudAuthRepository()
        fakeLocalAuthRepo = FakeAuthRepository()
        fakeProfileRepo = FakeUserProfileRepository()
        fakeAppSettingsRepo = FakeAppSettingsRepository()
        fakeHealthRepo = FakeHealthRepository()
        getUserProfileUseCase = GetUserProfileUseCase(fakeProfileRepo)
        syncUserProfileUseCase = SyncUserProfileUseCase(fakeProfileRepo)
        probeBoxHealthUseCase = ProbeBoxHealthUseCase(fakeHealthRepo)
        logoutLocalAdminUseCase = LogoutLocalAdminUseCase(fakeLocalAuthRepo)
        setFilteringStatusUseCase = SetFilteringStatusUseCase(fakeHealthRepo)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(): DashboardViewModel {
        return DashboardViewModel(
            cloudAuthRepository = fakeAuthRepo,
            getUserProfileUseCase = getUserProfileUseCase,
            syncUserProfileUseCase = syncUserProfileUseCase,
            appSettingsRepository = fakeAppSettingsRepo,
            probeBoxHealthUseCase = probeBoxHealthUseCase,
            logoutLocalAdminUseCase = logoutLocalAdminUseCase,
            setFilteringStatusUseCase = setFilteringStatusUseCase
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

        assertEquals(DashboardTab.HOME, viewModel.uiState.value.selectedTab)

        viewModel.selectTab(DashboardTab.CHILDREN)
        assertEquals(DashboardTab.CHILDREN, viewModel.uiState.value.selectedTab)

        viewModel.selectTab(DashboardTab.DEVICES)
        assertEquals(DashboardTab.DEVICES, viewModel.uiState.value.selectedTab)

        viewModel.selectTab(DashboardTab.ACTIVITY)
        assertEquals(DashboardTab.ACTIVITY, viewModel.uiState.value.selectedTab)

        viewModel.selectTab(DashboardTab.MORE)
        assertEquals(DashboardTab.MORE, viewModel.uiState.value.selectedTab)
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

        override suspend fun probeHealth(candidateBaseUrl: String): Result<BoxHealth> {
            lastProbedUrl = candidateBaseUrl
            return probeResult
        }

        override suspend fun getFilteringStatus(): Result<Boolean> = Result.success(filteringEnabled)

        override suspend fun setFilteringStatus(enabled: Boolean): Result<Boolean> {
            setFilteringResult?.let { return it }
            filteringEnabled = enabled
            return Result.success(enabled)
        }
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
        private val _sessionStatus = MutableStateFlow<LocalAdminSessionStatus>(LocalAdminSessionStatus.Unauthenticated)
        override val sessionStatus: Flow<LocalAdminSessionStatus> = _sessionStatus.asStateFlow()

        override suspend fun setup(credentials: LocalAdminCredentials): Result<LocalAdminUser> =
            Result.success(LocalAdminUser(id = 1, username = credentials.username))

        override suspend fun login(credentials: LocalAdminCredentials): Result<Unit> = Result.success(Unit)

        override suspend fun isInitialized(): Result<Boolean> = Result.success(true)

        override suspend fun changePassword(currentPassword: String, newPassword: String): Result<Unit> =
            Result.success(Unit)

        override suspend fun getCurrentAdmin(): Result<LocalAdminUser> =
            Result.success(LocalAdminUser(id = 1, username = "admin"))

        override suspend fun logout() {
            logoutCalled = true
        }
    }
}
