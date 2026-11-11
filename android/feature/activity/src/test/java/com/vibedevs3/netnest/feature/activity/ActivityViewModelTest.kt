package com.vibedevs3.netnest.feature.activity

import app.cash.turbine.test
import com.vibedevs3.netnest.domain.activity.model.ActivityEvent
import com.vibedevs3.netnest.domain.activity.model.ActivitySummary
import com.vibedevs3.netnest.domain.activity.model.QueryAction
import com.vibedevs3.netnest.domain.activity.model.TrafficRange
import com.vibedevs3.netnest.domain.activity.model.TrafficSeries
import com.vibedevs3.netnest.domain.activity.repository.ActivityRepository
import com.vibedevs3.netnest.domain.activity.usecase.ClearActivityUseCase
import com.vibedevs3.netnest.domain.activity.usecase.GetActivityEventsUseCase
import com.vibedevs3.netnest.domain.activity.usecase.GetActivitySummaryUseCase
import com.vibedevs3.netnest.domain.auth.repository.AppSettingsRepository
import com.vibedevs3.netnest.domain.device.model.Device
import com.vibedevs3.netnest.domain.device.repository.DeviceRepository
import com.vibedevs3.netnest.domain.device.usecase.ObserveDevicesUseCase
import com.vibedevs3.netnest.domain.profile.model.Profile
import com.vibedevs3.netnest.domain.profile.repository.ProfileRepository
import com.vibedevs3.netnest.domain.profile.usecase.ObserveProfilesUseCase
import com.vibedevs3.netnest.core.ui.text.UiText
import com.vibedevs3.netnest.feature.activity.model.ActivityFilterType
import com.vibedevs3.netnest.feature.activity.model.ClearActivityScope
import com.vibedevs3.netnest.feature.activity.viewmodel.ActivityViewModel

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
class ActivityViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private class FakeAppSettingsRepository : AppSettingsRepository {
        val storedUrl = MutableStateFlow<String?>("http://192.168.1.100:8000")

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

    private class FakeActivityRepository : ActivityRepository {
        var shouldFailEvents = false
        var eventsFailureException: Throwable = IOException("Network error fetching events")
        var shouldFailSummary = false

        val testEvents = mutableListOf(
            ActivityEvent(
                id = 1L,
                timestamp = "2026-10-16T10:00:00Z",
                deviceId = 101L,
                clientIp = "192.168.1.50",
                domain = "tracker.ads.com",
                action = QueryAction.BLOCK,
                category = "Advertising",
                ruleSource = "AdGuard Default",
                matchedRule = "||ads.com^"
            ),
            ActivityEvent(
                id = 2L,
                timestamp = "2026-10-16T10:01:00Z",
                deviceId = 102L,
                clientIp = "192.168.1.51",
                domain = "google.com",
                action = QueryAction.ALLOW,
                category = null,
                ruleSource = null,
                matchedRule = null
            ),
            ActivityEvent(
                id = 3L,
                timestamp = "2026-10-16T10:02:00Z",
                deviceId = 101L,
                clientIp = "192.168.1.50",
                domain = "gambling.site",
                action = QueryAction.BLOCK,
                category = "Gambling",
                ruleSource = "Parental Policy",
                matchedRule = "||gambling.site^"
            )
        )
        var testSummary = ActivitySummary(
            totalQueries = 3L,
            blockedQueries = 2L,
            allowedQueries = 1L,
            blockedByCategory = mapOf("Advertising" to 1, "Gambling" to 1)
        )

        var lastRequestedDeviceId: Long? = null
        var lastRequestedProfileId: Long? = null
        var lastRequestedAction: QueryAction? = null
        var clearResult: Result<Int> = Result.success(3)
        var lastClearedDeviceId: Long? = null
        var lastClearedProfileId: Long? = null

        override suspend fun getActivityEvents(
            skip: Int,
            limit: Int,
            deviceId: Long?,
            profileId: Long?,
            action: QueryAction?,
            category: String?,
            startTime: String?,
            endTime: String?
        ): Result<List<ActivityEvent>> {
            lastRequestedDeviceId = deviceId
            lastRequestedProfileId = profileId
            lastRequestedAction = action
            if (shouldFailEvents) {
                return Result.failure(eventsFailureException)
            }
            val filtered = testEvents.filter { event ->
                (action == null || event.action == action) &&
                (deviceId == null || event.deviceId == deviceId) &&
                (category == null || event.category.equals(category, ignoreCase = true))
            }
            return Result.success(filtered)
        }

        override suspend fun getActivitySummary(
            deviceId: Long?,
            profileId: Long?,
            startTime: String?,
            endTime: String?
        ): Result<ActivitySummary> {
            if (shouldFailSummary) {
                return Result.failure(IOException("Network error fetching summary"))
            }
            return Result.success(testSummary)
        }

        override suspend fun clearActivity(
            deviceId: Long?,
            profileId: Long?,
            action: QueryAction?
        ): Result<Int> {
            lastClearedDeviceId = deviceId
            lastClearedProfileId = profileId
            return clearResult
        }

        // The activity screen reads paged events, not the dashboard chart cache.
        override fun observeTrafficSeries(range: TrafficRange): Flow<TrafficSeries?> =
            MutableStateFlow(null)

        override suspend fun refreshTrafficSeries(
            range: TrafficRange,
            timezone: String
        ): Result<TrafficSeries> = Result.failure(UnsupportedOperationException("Not used here"))
    }

    private class FakeProfileRepository : ProfileRepository {
        val profilesFlow = MutableStateFlow<List<Profile>>(
            listOf(
                Profile(
                    id = 1,
                    name = "Ayaan",
                    description = null,
                    enabled = true,
                    policyId = null,
                    createdAt = "2026-10-15T00:00:00Z",
                    updatedAt = "2026-10-15T00:00:00Z"
                ),
                Profile(
                    id = 2,
                    name = "Sara",
                    description = null,
                    enabled = true,
                    policyId = null,
                    createdAt = "2026-10-15T00:00:00Z",
                    updatedAt = "2026-10-15T00:00:00Z"
                )
            )
        )
        override fun observeProfiles(): Flow<List<Profile>> = profilesFlow
        override fun observeProfile(id: Int): Flow<Profile?> = MutableStateFlow(null)
        override suspend fun syncProfiles(): Result<Unit> = Result.success(Unit)
        override suspend fun createProfile(name: String, description: String?, enabled: Boolean, policyId: Int?): Result<Profile> = Result.failure(NotImplementedError())
        override suspend fun updateProfile(id: Int, name: String?, description: String?, enabled: Boolean?, policyId: Int?): Result<Profile> = Result.failure(NotImplementedError())
        override suspend fun deleteProfile(id: Int): Result<Unit> = Result.success(Unit)
    }

    private class FakeDeviceRepository : DeviceRepository {
        val devicesFlow = MutableStateFlow<List<Device>>(
            listOf(
                Device(
                    id = 101,
                    name = "iPad",
                    ipAddress = "192.168.1.50",
                    networkIdentifier = "AA:BB:CC:DD:EE:01",
                    profileId = 1,
                    overridePolicyId = null,
                    enabled = true,
                    lastSeen = "2026-10-17T00:00:00Z",
                    createdAt = "2026-10-15T00:00:00Z",
                    updatedAt = "2026-10-15T00:00:00Z"
                )
            )
        )
        override fun observeDevices(): Flow<List<Device>> = devicesFlow
        override suspend fun syncDevices(): Result<Unit> = Result.success(Unit)
        override suspend fun addDevice(device: Device): Result<Unit> = Result.success(Unit)
        override suspend fun updateDevice(id: Int, name: String?, customName: String?, profileId: Int?, overridePolicyId: Int?, enabled: Boolean?): Result<Device> = Result.failure(NotImplementedError())
        override suspend fun deleteDevice(id: Int): Result<Unit> = Result.success(Unit)
    }

    private lateinit var appSettingsRepository: FakeAppSettingsRepository
    private lateinit var activityRepository: FakeActivityRepository
    private lateinit var profileRepository: FakeProfileRepository
    private lateinit var deviceRepository: FakeDeviceRepository
    private lateinit var getActivityEventsUseCase: GetActivityEventsUseCase
    private lateinit var getActivitySummaryUseCase: GetActivitySummaryUseCase
    private lateinit var clearActivityUseCase: ClearActivityUseCase
    private lateinit var observeProfilesUseCase: ObserveProfilesUseCase
    private lateinit var observeDevicesUseCase: ObserveDevicesUseCase

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        appSettingsRepository = FakeAppSettingsRepository()
        activityRepository = FakeActivityRepository()
        profileRepository = FakeProfileRepository()
        deviceRepository = FakeDeviceRepository()
        getActivityEventsUseCase = GetActivityEventsUseCase(activityRepository)
        getActivitySummaryUseCase = GetActivitySummaryUseCase(activityRepository)
        clearActivityUseCase = ClearActivityUseCase(activityRepository)
        observeProfilesUseCase = ObserveProfilesUseCase(profileRepository)
        observeDevicesUseCase = ObserveDevicesUseCase(deviceRepository)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(): ActivityViewModel {
        return ActivityViewModel(
            appSettingsRepository = appSettingsRepository,
            getActivityEventsUseCase = getActivityEventsUseCase,
            getActivitySummaryUseCase = getActivitySummaryUseCase,
            clearActivityUseCase = clearActivityUseCase,
            observeProfilesUseCase = observeProfilesUseCase,
            observeDevicesUseCase = observeDevicesUseCase
        )
    }


    @Test
    fun `initial state observes connected box and loads activity data`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertTrue(state.isBoxConnected)
            assertTrue(state.isBoxReachable)
            assertFalse(state.isLoading)
            assertEquals(2, state.events.size)
            assertTrue(state.events.all { it.isBlocked })
            assertNotNull(state.summary)
            assertEquals("3", state.summary?.totalQueries)
            assertEquals("2", state.summary?.blockedQueries)
            assertEquals(66, state.summary?.blockRatePercentage)
            assertEquals(listOf("Advertising", "Gambling"), state.availableCategories)
        }
    }

    @Test
    fun `when box is not connected, isBoxConnected is false`() = runTest {
        appSettingsRepository.storedUrl.value = null
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertFalse(state.isBoxConnected)
        }
    }


    @Test
    fun `device options only includes assigned devices and excludes unassigned devices`() = runTest {
        deviceRepository.devicesFlow.value = listOf(
            Device(
                id = 101,
                name = "Kid iPad",
                deviceCategory = "phone",
                ipAddress = "192.168.1.50",
                networkIdentifier = "AA:BB:CC:DD:EE:01",
                profileId = 1, // Assigned
                overridePolicyId = null,
                enabled = true,
                lastSeen = "2026-10-17T00:00:00Z",
                createdAt = "2026-10-15T00:00:00Z",
                updatedAt = "2026-10-15T00:00:00Z"
            ),
            Device(
                id = 102,
                name = "Living Room TV",
                ipAddress = "192.168.1.99",
                networkIdentifier = "AA:BB:CC:DD:EE:02",
                profileId = null, // Unassigned
                overridePolicyId = null,
                enabled = true,
                lastSeen = "2026-10-17T00:00:00Z",
                createdAt = "2026-10-15T00:00:00Z",
                updatedAt = "2026-10-15T00:00:00Z"
            )
        )

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            // Should contain "All Devices" + Kid iPad (id=101), but NOT Living Room TV (id=102)
            assertEquals(2, state.deviceOptions.size)
            assertEquals("All Devices", state.deviceOptions[0].name)
            assertNull(state.deviceOptions[0].id)
            assertEquals("Kid iPad", state.deviceOptions[1].name)
            assertEquals(101L, state.deviceOptions[1].id)
            assertEquals("phone", state.deviceOptions[1].category)
        }
    }

    @Test
    fun `filter BLOCKED_ONLY returns only blocked events`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onFilterSelected(ActivityFilterType.BLOCKED_ONLY)

        viewModel.uiState.test {
            val state = awaitItem()
            assertEquals(ActivityFilterType.BLOCKED_ONLY, state.selectedFilter)
            assertEquals(2, state.filteredEvents.size)
            assertTrue(state.filteredEvents.all { it.isBlocked })
        }
    }

    @Test
    fun `under Option A only blocked events are retained and allowed query filter returns empty`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onFilterSelected(ActivityFilterType.ALLOWED_ONLY)

        viewModel.uiState.test {
            val state = awaitItem()
            assertEquals(ActivityFilterType.ALLOWED_ONLY, state.selectedFilter)
            assertEquals(0, state.filteredEvents.size)
        }
    }

    @Test
    fun `category filter returns only events matching selected category`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onCategorySelected("Advertising")

        viewModel.uiState.test {
            val state = awaitItem()
            assertEquals("Advertising", state.selectedCategory)
            assertEquals(1, state.filteredEvents.size)
            assertEquals("tracker.ads.com", state.filteredEvents.first().domain)
        }
    }

    @Test
    fun `toggling selected category deselects it`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onCategorySelected("Advertising")
        viewModel.onCategorySelected("Advertising")

        viewModel.uiState.test {
            val state = awaitItem()
            assertNull(state.selectedCategory)
            assertEquals(2, state.filteredEvents.size)
        }
    }


    @Test
    fun `error when loading events updates errorMessage and stops loading`() = runTest {
        activityRepository.shouldFailEvents = true
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertFalse(state.isLoading)
            assertFalse(state.isBoxReachable)
            assertNotNull(state.errorMessage)
            assertTrue(state.events.isEmpty())
        }
    }

    @Test
    fun `retry after error re-fetches activity data successfully`() = runTest {
        activityRepository.shouldFailEvents = true
        val viewModel = createViewModel()
        advanceUntilIdle()

        activityRepository.shouldFailEvents = false
        viewModel.retry()
        advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertNull(state.errorMessage)
            assertEquals(2, state.events.size)
        }
    }

    @Test
    fun `selecting child filter updates selectedChildId and reloads with profileId`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onChildFilterSelected(1L)
        advanceUntilIdle()

        assertEquals(1L, activityRepository.lastRequestedProfileId)
        viewModel.uiState.test {
            val state = awaitItem()
            assertEquals(1L, state.selectedChildId)
            assertNull(state.selectedDeviceId)
        }
    }

    @Test
    fun `selecting device filter updates selectedDeviceId and reloads with deviceId`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onDeviceFilterSelected(101L)
        advanceUntilIdle()

        assertEquals(101L, activityRepository.lastRequestedDeviceId)
        viewModel.uiState.test {
            val state = awaitItem()
            assertEquals(101L, state.selectedDeviceId)
        }
    }

    @Test
    fun `onShowClearDialog and onDismissClearDialog toggles dialog visibility`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onShowClearDialog(ClearActivityScope.All)
        viewModel.uiState.test {
            val state = awaitItem()
            assertTrue(state.showClearDialog)
            assertEquals(ClearActivityScope.All, state.clearTargetScope)
        }

        viewModel.onDismissClearDialog()
        viewModel.uiState.test {
            val state = awaitItem()
            assertFalse(state.showClearDialog)
        }
    }

    @Test
    fun `confirmClearActivity deletes scoped activity and displays success message`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onShowClearDialog(ClearActivityScope.Profile(profileId = 2L, profileName = "Sara"))
        viewModel.confirmClearActivity()
        advanceUntilIdle()

        assertEquals(2L, activityRepository.lastClearedProfileId)
        viewModel.uiState.test {
            val state = awaitItem()
            assertFalse(state.showClearDialog)
            assertFalse(state.isClearing)
            assertNotNull(state.userMessage)
        }
    }

    @Test
    fun `dismissErrorMessage clears errorMessage from uiState`() = runTest {
        activityRepository.shouldFailEvents = true
        val viewModel = createViewModel()
        advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.errorMessage)

        viewModel.dismissErrorMessage()

        assertNull(viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `error during pull-to-refresh preserves existing events and sets errorMessage`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(2, viewModel.uiState.value.events.size)
        assertNull(viewModel.uiState.value.errorMessage)

        // Induce error on subsequent pull to refresh
        activityRepository.shouldFailEvents = true
        viewModel.loadActivityData(isPullToRefresh = true)
        advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertFalse(state.isRefreshing)
            // Existing events are preserved (offline-first resilience)
            assertEquals(2, state.events.size)
            assertNotNull(state.errorMessage)
        }
    }

    @Test
    fun `loadActivityData requests QueryAction BLOCK and never stores allowed events`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(QueryAction.BLOCK, activityRepository.lastRequestedAction)
        val events = viewModel.uiState.value.events
        assertTrue(events.isNotEmpty())
        assertTrue(events.all { it.isBlocked })
        assertFalse(events.any { it.domain == "google.com" })
    }

    @Test
    fun `ConnectException maps to box unreachable user-friendly error string`() = runTest {
        activityRepository.shouldFailEvents = true
        activityRepository.eventsFailureException = java.net.ConnectException("Failed to connect to /192.168.1.100:8000")
        val viewModel = createViewModel()
        advanceUntilIdle()

        val error = viewModel.uiState.value.errorMessage as? UiText.StringResource
        assertNotNull(error)
        assertEquals(R.string.activity_error_box_unreachable, error?.resId)
    }

    @Test
    fun `SocketTimeoutException maps to timeout user-friendly error string`() = runTest {
        activityRepository.shouldFailEvents = true
        activityRepository.eventsFailureException = java.net.SocketTimeoutException("Read timed out")
        val viewModel = createViewModel()
        advanceUntilIdle()

        val error = viewModel.uiState.value.errorMessage as? UiText.StringResource
        assertNotNull(error)
        assertEquals(R.string.activity_error_timeout, error?.resId)
    }

    @Test
    fun `rapid duplicate blocked queries in same burst are aggregated into single event with repeatCount`() = runTest {
        activityRepository.testEvents.clear()
        // Simulate an app bursting 15 queries to the same ad tracker in the same second
        repeat(15) { index ->
            activityRepository.testEvents.add(
                ActivityEvent(
                    id = index + 1L,
                    timestamp = "2026-10-16T10:00:00Z",
                    deviceId = 101L,
                    clientIp = "192.168.1.50",
                    domain = "burst.adserver.com",
                    action = QueryAction.BLOCK,
                    category = "Advertising",
                    ruleSource = "AdGuard Default",
                    matchedRule = "||burst.adserver.com^"
                )
            )
        }

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            // Aggregated into 1 timeline event instead of 15 identical duplicate cards!
            assertEquals(1, state.events.size)
            val event = state.events.first()
            assertEquals("burst.adserver.com", event.domain)
            assertEquals(15, event.repeatCount)
        }
    }

    @Test
    fun `child options include avatar resource IDs for each profile`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertEquals(3, state.childrenOptions.size)
            assertEquals("All Children", state.childrenOptions[0].name)
            assertNull(state.childrenOptions[0].avatarResId)

            assertEquals("Ayaan", state.childrenOptions[1].name)
            assertNotNull(state.childrenOptions[1].avatarResId)

            assertEquals("Sara", state.childrenOptions[2].name)
            assertNotNull(state.childrenOptions[2].avatarResId)
        }
    }

    @Test
    fun `activity events resolve clientInfo to device name instead of raw IP`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            val event1 = state.events.firstOrNull { it.domain == "tracker.ads.com" }
            assertNotNull(event1)
            // Instead of raw IP "192.168.1.50", clientInfo resolves to "iPad"
            assertEquals("iPad", event1?.clientInfo)
        }
    }

    @Test
    fun `activity events resolve clientInfo to customName when set`() = runTest {
        deviceRepository.devicesFlow.value = listOf(
            Device(
                id = 101,
                name = "iPad",
                customName = "Ayaan's Tablet",
                ipAddress = "192.168.1.50",
                networkIdentifier = "AA:BB:CC:DD:EE:01",
                profileId = 1,
                overridePolicyId = null,
                enabled = true,
                lastSeen = "2026-10-17T00:00:00Z",
                createdAt = "2026-10-15T00:00:00Z",
                updatedAt = "2026-10-15T00:00:00Z"
            )
        )

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            val event1 = state.events.firstOrNull { it.domain == "tracker.ads.com" }
            assertNotNull(event1)
            assertEquals("Ayaan's Tablet", event1?.clientInfo)
        }
    }
}

