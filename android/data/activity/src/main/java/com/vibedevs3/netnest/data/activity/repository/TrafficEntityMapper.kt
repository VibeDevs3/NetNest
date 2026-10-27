package com.vibedevs3.netnest.data.activity.repository

import com.vibedevs3.netnest.core.database.entity.TrafficBucketEntity
import com.vibedevs3.netnest.core.database.entity.TrafficSeriesMetaEntity
import com.vibedevs3.netnest.data.activity.remote.ActivityTimeseriesResponseDto
import com.vibedevs3.netnest.domain.activity.model.TrafficBucket
import com.vibedevs3.netnest.domain.activity.model.TrafficSeries
import com.vibedevs3.netnest.domain.activity.model.TrafficTotals

internal fun TrafficSeries.toMetaEntity(): TrafficSeriesMetaEntity = TrafficSeriesMetaEntity(
    rangeKey = range.apiValue,
    bucket = bucket,
    timezone = timezone,
    generatedAtUtc = generatedAtMillis,
    total = totals.total,
    blocked = totals.blocked,
    allowed = totals.allowed
)

internal fun TrafficBucket.toEntity(rangeKey: String): TrafficBucketEntity = TrafficBucketEntity(
    rangeKey = rangeKey,
    bucketStartUtc = startEpochMillis,
    bucketStartLocal = startLocal,
    total = total,
    blocked = blocked,
    allowed = allowed
)

internal fun TrafficBucketEntity.toDomain(): TrafficBucket = TrafficBucket(
    startLocal = bucketStartLocal,
    startEpochMillis = bucketStartUtc,
    total = total,
    blocked = blocked,
    allowed = allowed
)

/**
 * Rebuilds the domain series from cached Room rows.
 *
 * The range comes from the request rather than the meta row so a botched cache
 * write can never re-label a seven-day series as today's.
 */
internal fun buildCachedSeries(
    rangeApiValue: String,
    domainRange: com.vibedevs3.netnest.domain.activity.model.TrafficRange,
    meta: TrafficSeriesMetaEntity,
    buckets: List<TrafficBucketEntity>
): TrafficSeries = TrafficSeries(
    range = domainRange,
    bucket = meta.bucket,
    timezone = meta.timezone,
    generatedAtMillis = meta.generatedAtUtc,
    totals = TrafficTotals(
        total = meta.total,
        blocked = meta.blocked,
        allowed = meta.allowed
    ),
    buckets = buckets
        .filter { it.rangeKey == rangeApiValue }
        .sortedBy { it.bucketStartUtc }
        .map { it.toDomain() }
)

/**
 * Guard used before persisting a network response.
 */
internal fun ActivityTimeseriesResponseDto.isConsistentWith(rangeApiValue: String): Boolean =
    this.range == rangeApiValue && buckets.isNotEmpty()
