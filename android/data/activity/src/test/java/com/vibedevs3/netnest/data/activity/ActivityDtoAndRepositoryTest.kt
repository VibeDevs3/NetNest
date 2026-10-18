package com.vibedevs3.netnest.data.activity

import com.vibedevs3.netnest.data.activity.remote.ActivityApi
import com.vibedevs3.netnest.data.activity.remote.ActivityClearResponseDto
import com.vibedevs3.netnest.data.activity.remote.ActivityEventResponseDto
import com.vibedevs3.netnest.data.activity.remote.ActivitySummaryResponseDto
import com.vibedevs3.netnest.data.activity.remote.toDomain
import com.vibedevs3.netnest.data.activity.repository.ActivityRepositoryImpl
import com.vibedevs3.netnest.domain.activity.model.QueryAction
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.IOException

class ActivityDtoAndRepositoryTest {

    private class FakeActivityApi : ActivityApi {
        var shouldThrow = false
        var eventsResponse: List<ActivityEventResponseDto> = listOf(
            ActivityEventResponseDto(
                id = 10L,
                timestamp = "2026-10-16T15:30:00Z",
                deviceId = 1L,
                clientIp = "192.168.1.10",
                domain = "malware.bad",
                action = "BLOCK",
                category = "Security",
                ruleSource = "AdGuard",
                matchedRule = "||malware.bad^"
            ),
            ActivityEventResponseDto(
                id = 11L,
                timestamp = "2026-10-16T15:31:00Z",
                deviceId = 2L,
                clientIp = "192.168.1.20",
                domain = "wikipedia.org",
                action = "ALLOW"
            )
        )

        var summaryResponse: ActivitySummaryResponseDto = ActivitySummaryResponseDto(
            totalQueries = 250L,
            blockedQueries = 50L,
            allowedQueries = 200L,
            blockedByCategory = mapOf("Security" to 30, "Ads" to 20)
        )

        var clearResponse: ActivityClearResponseDto = ActivityClearResponseDto(
            status = "success",
            deletedCount = 10
        )

        override suspend fun getActivity(
            skip: Int?,
            limit: Int?,
            deviceId: Long?,
            profileId: Long?,
            action: String?,
            category: String?,
            startTime: String?,
            endTime: String?
        ): List<ActivityEventResponseDto> {
            if (shouldThrow) throw IOException("Failed HTTP call")
            return eventsResponse
        }

        override suspend fun getActivitySummary(
            deviceId: Long?,
            profileId: Long?,
            startTime: String?,
            endTime: String?
        ): ActivitySummaryResponseDto {
            if (shouldThrow) throw IOException("Failed HTTP call")
            return summaryResponse
        }

        override suspend fun clearActivity(
            deviceId: Long?,
            profileId: Long?,
            action: String?
        ): ActivityClearResponseDto {
            if (shouldThrow) throw IOException("Failed HTTP call")
            return clearResponse
        }
    }

    @Test
    fun `ActivityEventResponseDto toDomain maps correctly`() {
        val dto = ActivityEventResponseDto(
            id = 42L,
            timestamp = "2026-10-16T10:00:00Z",
            deviceId = 5L,
            clientIp = "192.168.0.15",
            domain = "facebook.com",
            action = "BLOCK",
            category = "Social",
            ruleSource = "Custom Rule",
            matchedRule = "||facebook.com^"
        )

        val domain = dto.toDomain()
        assertEquals(42L, domain.id)
        assertEquals("2026-10-16T10:00:00Z", domain.timestamp)
        assertEquals(5L, domain.deviceId)
        assertEquals("192.168.0.15", domain.clientIp)
        assertEquals("facebook.com", domain.domain)
        assertEquals(QueryAction.BLOCK, domain.action)
        assertEquals("Social", domain.category)
        assertEquals("Custom Rule", domain.ruleSource)
        assertEquals("||facebook.com^", domain.matchedRule)
    }

    @Test
    fun `ActivitySummaryResponseDto toDomain maps correctly`() {
        val dto = ActivitySummaryResponseDto(
            totalQueries = 500L,
            blockedQueries = 100L,
            allowedQueries = 400L,
            blockedByCategory = mapOf("Adult" to 80, "Gambling" to 20)
        )

        val domain = dto.toDomain()
        assertEquals(500L, domain.totalQueries)
        assertEquals(100L, domain.blockedQueries)
        assertEquals(400L, domain.allowedQueries)
        assertEquals(20, domain.blockRatePercentage)
        assertEquals(2, domain.blockedByCategory.size)
    }

    @Test
    fun `ActivityRepositoryImpl getActivityEvents returns success on valid response`() = runTest {
        val api = FakeActivityApi()
        val repo = ActivityRepositoryImpl(api)

        val result = repo.getActivityEvents(limit = 10, action = QueryAction.BLOCK)
        assertTrue(result.isSuccess)
        val list = result.getOrNull()
        assertEquals(2, list?.size)
        assertEquals(QueryAction.BLOCK, list?.first()?.action)
        assertEquals("malware.bad", list?.first()?.domain)
    }

    @Test
    fun `ActivityRepositoryImpl getActivityEvents returns failure on exception`() = runTest {
        val api = FakeActivityApi().apply { shouldThrow = true }
        val repo = ActivityRepositoryImpl(api)

        val result = repo.getActivityEvents()
        assertTrue(result.isFailure)
        assertEquals("Failed HTTP call", result.exceptionOrNull()?.message)
    }

    @Test
    fun `ActivityRepositoryImpl getActivitySummary returns success`() = runTest {
        val api = FakeActivityApi()
        val repo = ActivityRepositoryImpl(api)

        val result = repo.getActivitySummary()
        assertTrue(result.isSuccess)
        val summary = result.getOrNull()
        assertEquals(250L, summary?.totalQueries)
        assertEquals(50L, summary?.blockedQueries)
    }

    @Test
    fun `ActivityRepositoryImpl clearActivity returns success with deletedCount`() = runTest {
        val api = FakeActivityApi()
        val repo = ActivityRepositoryImpl(api)

        val result = repo.clearActivity(deviceId = 1L, profileId = 2L, action = QueryAction.BLOCK)
        assertTrue(result.isSuccess)
        assertEquals(10, result.getOrNull())
    }

    @Test
    fun `ActivityRepositoryImpl clearActivity returns failure on error`() = runTest {
        val api = FakeActivityApi().apply { shouldThrow = true }
        val repo = ActivityRepositoryImpl(api)

        val result = repo.clearActivity()
        assertTrue(result.isFailure)
        assertEquals("Failed HTTP call", result.exceptionOrNull()?.message)
    }
}
