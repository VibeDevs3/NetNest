package com.vibedevs3.netnest.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Provenance of a cached traffic series.
 *
 * The dashboard must never present cached numbers as live. This row records when
 * the box generated the data, which window it covers, and the totals it reported
 * so the UI can label the chart with an honest "as of" timestamp.
 *
 * @property rangeKey Requested window ("today" or "7d").
 * @property bucket Granularity returned by the box ("hour" or "day").
 * @property timezone IANA timezone used to align bucket boundaries.
 * @property generatedAtUtc Box-generated timestamp as epoch milliseconds (UTC).
 * @property total Total queries across the window as reported by the box.
 * @property blocked Total blocked queries across the window.
 * @property allowed Total allowed queries across the window.
 */
@Entity(tableName = "traffic_series_meta")
data class TrafficSeriesMetaEntity(
    @PrimaryKey
    val rangeKey: String,
    val bucket: String,
    val timezone: String,
    val generatedAtUtc: Long,
    val total: Int,
    val blocked: Int,
    val allowed: Int
)
