package com.vibedevs3.netnest.domain.activity.model

/**
 * Supported dashboard traffic windows.
 *
 * @property apiValue Value sent to `GET /activity/timeseries?range=`.
 * @property defaultBucket Natural granularity for the window.
 */
enum class TrafficRange(val apiValue: String, val defaultBucket: String) {
    TODAY("today", "hour"),
    SEVEN_DAYS("7d", "day")
}

/**
 * One bucket of observed query volume.
 *
 * @property startLocal Bucket start exactly as reported by the box, including
 * its UTC offset. Used for labels so a timezone change never relabels history.
 * @property startEpochMillis Bucket start in epoch milliseconds (UTC).
 * @property total Queries observed in the bucket.
 * @property blocked Queries blocked in the bucket.
 * @property allowed Queries allowed in the bucket.
 */
data class TrafficBucket(
    val startLocal: String,
    val startEpochMillis: Long,
    val total: Int,
    val blocked: Int,
    val allowed: Int
)

/**
 * Window totals reported by the box, not recomputed by the client.
 */
data class TrafficTotals(
    val total: Int = 0,
    val blocked: Int = 0,
    val allowed: Int = 0
)

/**
 * A complete, truthful traffic series.
 *
 * Every bucket in the requested window is present, including empty ones. The
 * series carries the instant the box generated it so the UI can label the chart
 * honestly instead of implying live data.
 *
 * @property generatedAtMillis Box generation time in epoch milliseconds.
 */
data class TrafficSeries(
    val range: TrafficRange,
    val bucket: String,
    val timezone: String,
    val generatedAtMillis: Long,
    val totals: TrafficTotals,
    val buckets: List<TrafficBucket>
) {
    /**
     * True when the snapshot is older than [maxAgeMillis] relative to [nowMillis].
     *
     * Cached data is still useful; it just must not be presented as current.
     */
    fun isStale(
        nowMillis: Long,
        maxAgeMillis: Long = DEFAULT_MAX_AGE_MILLIS
    ): Boolean = nowMillis - generatedAtMillis > maxAgeMillis

    /**
     * Groups buckets for display without inventing data.
     *
     * The 24-hour window is folded into 8 three-hour bars by summing real
     * buckets. If the bucket count is not divisible by [groupSize] (for example a
     * seven-day series), the buckets are returned unchanged so nothing is lost.
     */
    fun chartBuckets(groupSize: Int = DEFAULT_CHART_GROUP_SIZE): List<TrafficChartBucket> {
        if (groupSize <= 1 || buckets.isEmpty() || buckets.size % groupSize != 0) {
            return buckets.map { TrafficChartBucket(it.startLocal, it.total, it.blocked) }
        }
        return buckets.chunked(groupSize).map { group ->
            TrafficChartBucket(
                startLocal = group.first().startLocal,
                total = group.sumOf { it.total },
                blocked = group.sumOf { it.blocked }
            )
        }
    }

    companion object {
        /** Snapshots older than this are labelled as cached, not live. */
        const val DEFAULT_MAX_AGE_MILLIS: Long = 15 * 60 * 1000L

        /** Three-hour bars for the 24-hour window. */
        const val DEFAULT_CHART_GROUP_SIZE: Int = 3
    }
}

/**
 * Aggregated chart bar derived only from persisted buckets.
 */
data class TrafficChartBucket(
    val startLocal: String,
    val total: Int,
    val blocked: Int
)
