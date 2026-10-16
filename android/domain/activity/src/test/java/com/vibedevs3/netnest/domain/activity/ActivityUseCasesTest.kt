package com.vibedevs3.netnest.domain.activity

import com.vibedevs3.netnest.domain.activity.model.ActivityEvent
import com.vibedevs3.netnest.domain.activity.model.ActivitySummary
import com.vibedevs3.netnest.domain.activity.model.QueryAction
import com.vibedevs3.netnest.domain.activity.repository.ActivityRepository
import com.vibedevs3.netnest.domain.activity.usecase.GetActivityEventsUseCase
import com.vibedevs3.netnest.domain.activity.usecase.GetActivitySummaryUseCase
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.IOException

class ActivityUseCasesTest {

    private class FakeActivityRepository : ActivityRepository {
        var eventsResult: Result<List<ActivityEvent>> = Result.success(emptyList())
        var summaryResult: Result<ActivitySummary> = Result.success(ActivitySummary())

        override suspend fun getActivityEvents(
            skip: Int,
            limit: Int,
            deviceId: Long?,
            action: QueryAction?,
            category: String?,
            startTime: String?,
            endTime: String?
        ): Result<List<ActivityEvent>> = eventsResult

        override suspend fun getActivitySummary(
            deviceId: Long?,
            startTime: String?,
            endTime: String?
        ): Result<ActivitySummary> = summaryResult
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

        val result = useCase(limit = 50, action = QueryAction.ALLOW)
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

        val result = useCase()
        assertTrue(result.isSuccess)
        assertEquals(100L, result.getOrNull()?.totalQueries)
        assertEquals(25, result.getOrNull()?.blockRatePercentage)
    }
}
