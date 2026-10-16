package com.vibedevs3.netnest.feature.activity

import app.cash.turbine.test
import com.vibedevs3.netnest.domain.activity.model.ActivityEvent
import com.vibedevs3.netnest.domain.activity.model.ActivitySummary
import com.vibedevs3.netnest.domain.activity.model.QueryAction
import com.vibedevs3.netnest.domain.activity.repository.ActivityRepository
import com.vibedevs3.netnest.domain.activity.usecase.GetActivityEventsUseCase
import com.vibedevs3.netnest.domain.activity.usecase.GetActivitySummaryUseCase
import com.vibedevs3.netnest.domain.auth.repository.AppSettingsRepository
import com.vibedevs3.netnest.feature.activity.model.ActivityFilterType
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

        override suspend fun getActivityEvents(
            skip: Int,
            limit: Int,
            deviceId: Long?,
            action: QueryAction?,
            category: String?,
            startTime: String?,
            endTime: String?
        ): Result<List<ActivityEvent>> {
            if (shouldFailEvents) {
                return Result.failure(IOException("Network error fetching events"))
            }
            return Result.success(testEvents)
        }

        override suspend fun getActivitySummary(
            deviceId: Long?,
            startTime: String?,
            endTime: String?
        ): Result<ActivitySummary> {
            if (shouldFailSummary) {
                return Result.failure(IOException("Network error fetching summary"))
            }
            return Result.success(testSummary)
        }
    }

    private lateinit var appSettingsRepository: FakeAppSettingsRepository
    private lateinit var activityRepository: FakeActivityRepository
    private lateinit var getActivityEventsUseCase: GetActivityEventsUseCase
    private lateinit var getActivitySummaryUseCase: GetActivitySummaryUseCase

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        appSettingsRepository = FakeAppSettingsRepository()
        activityRepository = FakeActivityRepository()
        getActivityEventsUseCase = GetActivityEventsUseCase(activityRepository)
        getActivitySummaryUseCase = GetActivitySummaryUseCase(activityRepository)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(): ActivityViewModel {
        return ActivityViewModel(
            appSettingsRepository = appSettingsRepository,
            getActivityEventsUseCase = getActivityEventsUseCase,
            getActivitySummaryUseCase = getActivitySummaryUseCase
        )
    }

    @Test
    fun `initial state observes connected box and loads activity data`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertTrue(state.isBoxConnected)
            assertFalse(state.isLoading)
            assertEquals(3, state.events.size)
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
    fun `search query filters events by domain`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onSearchQueryChanged("google")

        viewModel.uiState.test {
            val state = awaitItem()
            assertEquals("google", state.searchQuery)
            assertEquals(1, state.filteredEvents.size)
            assertEquals("google.com", state.filteredEvents.first().domain)
        }
    }

    @Test
    fun `search query filters events by client info`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onSearchQueryChanged("192.168.1.51")

        viewModel.uiState.test {
            val state = awaitItem()
            assertEquals(1, state.filteredEvents.size)
            assertEquals("google.com", state.filteredEvents.first().domain)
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
    fun `filter ALLOWED_ONLY returns only allowed events`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onFilterSelected(ActivityFilterType.ALLOWED_ONLY)

        viewModel.uiState.test {
            val state = awaitItem()
            assertEquals(ActivityFilterType.ALLOWED_ONLY, state.selectedFilter)
            assertEquals(1, state.filteredEvents.size)
            assertFalse(state.filteredEvents.first().isBlocked)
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
            assertEquals(3, state.filteredEvents.size)
        }
    }

    @Test
    fun `isSearchEmpty is true when search query yields no matches`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onSearchQueryChanged("nonexistentdomain12345.xyz")

        viewModel.uiState.test {
            val state = awaitItem()
            assertTrue(state.isSearchEmpty)
            assertEquals(0, state.filteredEvents.size)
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
            assertEquals(3, state.events.size)
        }
    }
}
