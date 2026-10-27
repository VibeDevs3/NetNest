package com.vibedevs3.netnest.data.activity

import com.vibedevs3.netnest.core.database.TrafficDao
import com.vibedevs3.netnest.core.database.entity.TrafficBucketEntity
import com.vibedevs3.netnest.core.database.entity.TrafficSeriesMetaEntity
import com.vibedevs3.netnest.data.activity.remote.ActivityApi
import com.vibedevs3.netnest.data.activity.remote.ActivityBucketDto
import com.vibedevs3.netnest.data.activity.remote.ActivityClearResponseDto
import com.vibedevs3.netnest.data.activity.remote.ActivityEventResponseDto
import com.vibedevs3.netnest.data.activity.remote.ActivitySummaryResponseDto
import com.vibedevs3.netnest.data.activity.remote.ActivityTimeseriesResponseDto
import com.vibedevs3.netnest.data.activity.remote.ActivityTotalsDto
import com.vibedevs3.netnest.data.activity.remote.toDomain
import com.vibedevs3.netnest.data.activity.remote.toDomainOrNull
import com.vibedevs3.netnest.data.activity.repository.ActivityRepositoryImpl
import com.vibedevs3.netnest.domain.activity.model.QueryAction
import com.vibedevs3.netnest.domain.activity.model.TrafficRange
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.IOException

class ActivityDtoAndRepositoryTest {

    private class FakeActivityApi : ActivityApi {
        var shouldThrow = false
        var timeseriesResponse: ActivityTimeseriesResponseDto = ActivityTimeseriesResponseDto(
            range = "today",
            bucket = "hour",
            tz = "Asia/Dhaka",
            generatedAt = "2026-10-27T10:00:00Z",
            totals = ActivityTotalsDto(total = 30, blocked = 10, allowed = 20),
            buckets = listOf(
                ActivityBucketDto("2026-10-27T00:00:00+06:00", total = 10, blocked = 3, allowed = 7),
                ActivityBucketDto("2026-10-27T01:00:00+06:00", total = 20, blocked = 7, allowed = 13)
            )
        )
        var lastRange: String? = null
        var lastBucket: String? = null
        var lastTimezone: String? = null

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

        override suspend fun getActivityTimeseries(
            range: String,
            bucket: String,
            timezone: String
        ): ActivityTimeseriesResponseDto {
            if (shouldThrow) throw IOException("Failed HTTP call")
            lastRange = range
            lastBucket = bucket
            lastTimezone = timezone
            return timeseriesResponse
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

    /**
     * In-memory TrafficDao. The concrete transaction methods are reused as-is so
     * the production delete-then-insert ordering is what the tests exercise.
     */
    private class FakeTrafficDao : TrafficDao() {
        val buckets = MutableStateFlow<List<TrafficBucketEntity>>(emptyList())
        val meta = MutableStateFlow<TrafficSeriesMetaEntity?>(null)
        var replaceCount = 0
        var lastReplacedRange: String? = null
        var lastReplacedBuckets: List<TrafficBucketEntity> = emptyList()

        override fun observeBuckets(rangeKey: String): Flow<List<TrafficBucketEntity>> = buckets
        override fun observeMeta(rangeKey: String): Flow<TrafficSeriesMetaEntity?> = meta
        override fun getBuckets(rangeKey: String): List<TrafficBucketEntity> = buckets.value
        override fun getMeta(rangeKey: String): TrafficSeriesMetaEntity? = meta.value
        override fun insertBuckets(buckets: List<TrafficBucketEntity>) {
            this.buckets.value = buckets
        }
        override fun upsertMeta(meta: TrafficSeriesMetaEntity) {
            this.meta.value = meta
        }
        override fun deleteBuckets(rangeKey: String): Int {
            val removed = buckets.value.size
            buckets.value = emptyList()
            return removed
        }
        override fun deleteMeta(rangeKey: String): Int {
            val removed = if (meta.value != null) 1 else 0
            meta.value = null
            return removed
        }
        override fun clearBuckets(): Int {
            val removed = buckets.value.size
            buckets.value = emptyList()
            return removed
        }
        override fun clearMeta(): Int {
            val removed = if (meta.value != null) 1 else 0
            meta.value = null
            return removed
        }

        override fun replaceSeries(
            rangeKey: String,
            buckets: List<TrafficBucketEntity>,
            meta: TrafficSeriesMetaEntity
        ) {
            replaceCount++
            lastReplacedRange = rangeKey
            lastReplacedBuckets = buckets
            super.replaceSeries(rangeKey, buckets, meta)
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
        val repo = ActivityRepositoryImpl(api, FakeTrafficDao())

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
        val repo = ActivityRepositoryImpl(api, FakeTrafficDao())

        val result = repo.getActivityEvents()
        assertTrue(result.isFailure)
        assertEquals("Failed HTTP call", result.exceptionOrNull()?.message)
    }

    @Test
    fun `ActivityRepositoryImpl getActivitySummary returns success`() = runTest {
        val api = FakeActivityApi()
        val repo = ActivityRepositoryImpl(api, FakeTrafficDao())

        val result = repo.getActivitySummary()
        assertTrue(result.isSuccess)
        val summary = result.getOrNull()
        assertEquals(250L, summary?.totalQueries)
        assertEquals(50L, summary?.blockedQueries)
    }

    @Test
    fun `ActivityRepositoryImpl clearActivity returns success with deletedCount`() = runTest {
        val api = FakeActivityApi()
        val repo = ActivityRepositoryImpl(api, FakeTrafficDao())

        val result = repo.clearActivity(deviceId = 1L, profileId = 2L, action = QueryAction.BLOCK)
        assertTrue(result.isSuccess)
        assertEquals(10, result.getOrNull())
    }

    @Test
    fun `ActivityRepositoryImpl clearActivity returns failure on error`() = runTest {
        val api = FakeActivityApi().apply { shouldThrow = true }
        val repo = ActivityRepositoryImpl(api, FakeTrafficDao())

        val result = repo.clearActivity()
        assertTrue(result.isFailure)
        assertEquals("Failed HTTP call", result.exceptionOrNull()?.message)
    }

    @Test
    fun `timeseries response maps to a truthful domain series`() {
        val series = FakeActivityApi().timeseriesResponse.toDomainOrNull()

        assertNotNull(series)
        assertEquals(TrafficRange.TODAY, series?.range)
        assertEquals("hour", series?.bucket)
        assertEquals("Asia/Dhaka", series?.timezone)
        assertEquals(30, series?.totals?.total)
        assertEquals(2, series?.buckets?.size)
        // 01:00+06:00 == 19:00Z on the previous UTC day.
        assertEquals(20, series?.buckets?.last()?.total)
    }

    @Test
    fun `timeseries response with no buckets is rejected instead of persisted empty`() {
        val dto = FakeActivityApi().timeseriesResponse.copy(buckets = emptyList())
        assertNull(dto.toDomainOrNull())
    }

    @Test
    fun `timeseries response with unknown range is rejected`() {
        val dto = FakeActivityApi().timeseriesResponse.copy(range = "30d")
        assertNull(dto.toDomainOrNull())
    }

    @Test
    fun `refreshTrafficSeries persists buckets and meta for the requested window`() = runTest {
        val api = FakeActivityApi()
        val dao = FakeTrafficDao()
        val repo = ActivityRepositoryImpl(api, dao)

        val result = repo.refreshTrafficSeries(TrafficRange.TODAY, "Asia/Dhaka")

        assertTrue(result.isSuccess)
        assertEquals("today", api.lastRange)
        assertEquals("hour", api.lastBucket)
        assertEquals("Asia/Dhaka", api.lastTimezone)
        assertEquals(1, dao.replaceCount)
        assertEquals("today", dao.lastReplacedRange)
        assertEquals(2, dao.lastReplacedBuckets.size)
        assertEquals("today", dao.meta.value?.rangeKey)
        assertEquals(30, dao.meta.value?.total)
    }

    @Test
    fun `observeTrafficSeries rebuilds the series from the cache`() = runTest {
        val dao = FakeTrafficDao()
        dao.replaceSeries(
            rangeKey = "today",
            buckets = listOf(
                TrafficBucketEntity("today", 1_000L, "2026-10-27T00:00:00+06:00", 10, 3, 7),
                TrafficBucketEntity("today", 2_000L, "2026-10-27T01:00:00+06:00", 5, 1, 4)
            ),
            meta = TrafficSeriesMetaEntity(
                rangeKey = "today",
                bucket = "hour",
                timezone = "Asia/Dhaka",
                generatedAtUtc = 5_000L,
                total = 15,
                blocked = 4,
                allowed = 11
            )
        )
        val repo = ActivityRepositoryImpl(FakeActivityApi(), dao)

        val series = repo.observeTrafficSeries(TrafficRange.TODAY).first()

        assertNotNull(series)
        assertEquals(2, series?.buckets?.size)
        assertEquals(15, series?.totals?.total)
        assertEquals("2026-10-27T01:00:00+06:00", series?.buckets?.last()?.startLocal)
    }

    @Test
    fun `refresh failure leaves the previous snapshot intact`() = runTest {
        val dao = FakeTrafficDao()
        dao.replaceSeries(
            rangeKey = "today",
            buckets = listOf(
                TrafficBucketEntity("today", 1_000L, "2026-10-27T00:00:00+06:00", 10, 3, 7)
            ),
            meta = TrafficSeriesMetaEntity(
                rangeKey = "today",
                bucket = "hour",
                timezone = "Asia/Dhaka",
                generatedAtUtc = 5_000L,
                total = 10,
                blocked = 3,
                allowed = 7
            )
        )
        val api = FakeActivityApi().apply { shouldThrow = true }
        val repo = ActivityRepositoryImpl(api, dao)

        val result = repo.refreshTrafficSeries(TrafficRange.TODAY, "Asia/Dhaka")

        assertTrue(result.isFailure)
        assertEquals(1, dao.lastReplacedBuckets.size)
        assertEquals(5_000L, dao.meta.value?.generatedAtUtc)
    }

    @Test
    fun `refresh rejects a response for the wrong window`() = runTest {
        val api = FakeActivityApi().apply {
            timeseriesResponse = timeseriesResponse.copy(range = "7d")
        }
        val dao = FakeTrafficDao()
        val repo = ActivityRepositoryImpl(api, dao)

        val result = repo.refreshTrafficSeries(TrafficRange.TODAY, "Asia/Dhaka")

        assertTrue(result.isFailure)
        assertEquals(0, dao.replaceCount)
    }
}
