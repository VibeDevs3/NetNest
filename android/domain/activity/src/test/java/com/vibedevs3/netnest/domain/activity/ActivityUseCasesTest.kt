package com.vibedevs3.netnest.domain.activity

import com.vibedevs3.netnest.domain.activity.model.ActivityEvent
import com.vibedevs3.netnest.domain.activity.model.ActivitySummary
import com.vibedevs3.netnest.domain.activity.model.QueryAction
import com.vibedevs3.netnest.domain.activity.model.TrafficBucket
import com.vibedevs3.netnest.domain.activity.model.TrafficRange
import com.vibedevs3.netnest.domain.activity.model.TrafficSeries
import com.vibedevs3.netnest.domain.activity.model.TrafficTotals
import com.vibedevs3.netnest.domain.activity.repository.ActivityRepository
import com.vibedevs3.netnest.domain.activity.usecase.ClearActivityUseCase
import com.vibedevs3.netnest.domain.activity.usecase.GetActivityEventsUseCase
import com.vibedevs3.netnest.domain.activity.usecase.GetActivitySummaryUseCase
import com.vibedevs3.netnest.domain.activity.usecase.ObserveTrafficSeriesUseCase
import com.vibedevs3.netnest.domain.activity.usecase.RefreshTrafficSeriesUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.IOException

class ActivityUseCasesTest {

    private class FakeActivityRepository : ActivityRepository {
        var eventsResult: Result<List<ActivityEvent>> = Result.success(emptyList())
        var summaryResult: Result<ActivitySummary> = Result.success(ActivitySummary())
        var clearResult: Result<Int> = Result.success(0)
        var lastClearDeviceId: Long? = null
        var lastClearProfileId: Long? = null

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
        ): Result<Int> {
            lastClearDeviceId = deviceId
            lastClearProfileId = profileId
            return clearResult
        }

        override fun observeTrafficSeries(range: TrafficRange): Flow<TrafficSeries?> =
            MutableStateFlow(trafficSeries)

        override suspend fun refreshTrafficSeries(
            range: TrafficRange,
            timezone: String
        ): Result<TrafficSeries> {
            lastTrafficRange = range
            lastTrafficTimezone = timezone
            return trafficResult
        }

        var trafficSeries: TrafficSeries? = null
        var trafficResult: Result<TrafficSeries> =
            Result.failure(IllegalStateException("not configured"))
        var lastTrafficRange: TrafficRange? = null
        var lastTrafficTimezone: String? = null
    }

    @Test
    fun `GetActivityEventsUseCase delegates parameters and returns success`() = runTest {
        val repo = FakeActivityRepository()
        val event = ActivityEvent(
            id = 1L,
            timestamp = "2026-10-16T12:00:00Z",
            domain = "example.com",
            action = QueryAction.ALLOW
        )
        repo.eventsResult = Result.success(listOf(event))
        val useCase = GetActivityEventsUseCase(repo)

        val result = useCase(limit = 50, action = QueryAction.ALLOW, profileId = 2L)
        assertTrue(result.isSuccess)
        assertEquals(1, result.getOrNull()?.size)
        assertEquals("example.com", result.getOrNull()?.first()?.domain)
    }

    @Test
    fun `GetActivityEventsUseCase propagates failure`() = runTest {
        val repo = FakeActivityRepository()
        repo.eventsResult = Result.failure(IOException("Server timeout"))
        val useCase = GetActivityEventsUseCase(repo)

        val result = useCase()
        assertTrue(result.isFailure)
        assertEquals("Server timeout", result.exceptionOrNull()?.message)
    }

    @Test
    fun `GetActivitySummaryUseCase returns summary successfully`() = runTest {
        val repo = FakeActivityRepository()
        val summary = ActivitySummary(
            totalQueries = 100,
            blockedQueries = 25,
            allowedQueries = 75,
            blockedByCategory = mapOf("Ads" to 25)
        )
        repo.summaryResult = Result.success(summary)
        val useCase = GetActivitySummaryUseCase(repo)

        val result = useCase(profileId = 1L)
        assertTrue(result.isSuccess)
        assertEquals(100L, result.getOrNull()?.totalQueries)
        assertEquals(25, result.getOrNull()?.blockRatePercentage)
    }

    @Test
    fun `ClearActivityUseCase delegates scope and returns deleted count`() = runTest {
        val repo = FakeActivityRepository()
        repo.clearResult = Result.success(42)
        val useCase = ClearActivityUseCase(repo)

        val result = useCase(profileId = 5L)
        assertTrue(result.isSuccess)
        assertEquals(42, result.getOrNull())
        assertEquals(5L, repo.lastClearProfileId)
    }

    @Test
    fun `ObserveTrafficSeriesUseCase streams the persisted series`() = runTest {
        val repo = FakeActivityRepository()
        val series = TrafficSeries(
            range = TrafficRange.TODAY,
            bucket = "hour",
            timezone = "Asia/Dhaka",
            generatedAtMillis = 1_700_000_000_000L,
            totals = TrafficTotals(total = 10, blocked = 2, allowed = 8),
            buckets = listOf(
                TrafficBucket("2026-10-27T00:00:00+06:00", 1_700_000_000_000L, 10, 2, 8)
            )
        )
        repo.trafficSeries = series

        val emitted = ObserveTrafficSeriesUseCase(repo)(TrafficRange.TODAY).first()

        assertEquals(series, emitted)
    }

    @Test
    fun `RefreshTrafficSeriesUseCase passes range and timezone`() = runTest {
        val repo = FakeActivityRepository()
        val series = TrafficSeries(
            range = TrafficRange.SEVEN_DAYS,
            bucket = "day",
            timezone = "Asia/Dhaka",
            generatedAtMillis = 1_700_000_000_000L,
            totals = TrafficTotals(total = 0, blocked = 0, allowed = 0),
            buckets = emptyList()
        )
        repo.trafficResult = Result.success(series)

        val result = RefreshTrafficSeriesUseCase(repo)(TrafficRange.SEVEN_DAYS, "Asia/Dhaka")

        assertTrue(result.isSuccess)
        assertEquals(TrafficRange.SEVEN_DAYS, repo.lastTrafficRange)
        assertEquals("Asia/Dhaka", repo.lastTrafficTimezone)
    }
}

