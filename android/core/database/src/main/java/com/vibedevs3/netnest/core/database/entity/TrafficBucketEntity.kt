package com.vibedevs3.netnest.core.database.entity

import androidx.room.Entity

/**
 * Cached query-volume bucket for the dashboard chart.
 *
 * The series is persisted so the chart renders instantly on launch and keeps a
 * truthful snapshot while the box is unreachable. Every row belongs to exactly
 * one [rangeKey] window; a refresh replaces the whole window atomically.
 *
 * @property rangeKey Requested window ("today" or "7d").
 * @property bucketStartUtc Bucket start as epoch milliseconds (UTC). Part of the
 * primary key so re-fetching the same window is an idempotent upsert.
 * @property bucketStartLocal Bucket start exactly as returned by the box,
 * including its UTC offset, so labels never drift across timezones.
 * @property total Queries observed in the bucket.
 * @property blocked Queries blocked in the bucket.
 * @property allowed Queries allowed in the bucket.
 */
@Entity(
    tableName = "traffic_buckets",
    primaryKeys = ["rangeKey", "bucketStartUtc"]
)
data class TrafficBucketEntity(
    val rangeKey: String,
    val bucketStartUtc: Long,
    val bucketStartLocal: String,
    val total: Int,
    val blocked: Int,
    val allowed: Int
)
