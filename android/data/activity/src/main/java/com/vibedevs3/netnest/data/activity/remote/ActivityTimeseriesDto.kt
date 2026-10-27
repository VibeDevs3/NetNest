package com.vibedevs3.netnest.data.activity.remote

import com.vibedevs3.netnest.domain.activity.model.TrafficBucket
import com.vibedevs3.netnest.domain.activity.model.TrafficRange
import com.vibedevs3.netnest.domain.activity.model.TrafficSeries
import com.vibedevs3.netnest.domain.activity.model.TrafficTotals
import java.time.Instant
import java.time.OffsetDateTime
import java.time.format.DateTimeParseException
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ActivityTotalsDto(
    @SerialName("total") val total: Int = 0,
    @SerialName("blocked") val blocked: Int = 0,
    @SerialName("allowed") val allowed: Int = 0
)

@Serializable
data class ActivityBucketDto(
    @SerialName("start") val start: String,
    @SerialName("total") val total: Int = 0,
    @SerialName("blocked") val blocked: Int = 0,
    @SerialName("allowed") val allowed: Int = 0
)

@Serializable
data class ActivityTimeseriesResponseDto(
    @SerialName("range") val range: String,
    @SerialName("bucket") val bucket: String,
    @SerialName("tz") val tz: String,
    @SerialName("generated_at") val generatedAt: String,
    @SerialName("totals") val totals: ActivityTotalsDto,
    @SerialName("buckets") val buckets: List<ActivityBucketDto> = emptyList()
)

/**
 * Parses an ISO-8601 instant that may carry either a UTC offset or a `Z` suffix.
 */
internal fun parseIsoInstantMillis(raw: String): Long? = try {
    OffsetDateTime.parse(raw).toInstant().toEpochMilli()
} catch (_: DateTimeParseException) {
    try {
        Instant.parse(raw).toEpochMilli()
    } catch (_: DateTimeParseException) {
        null
    }
}

/**
 * Converts the wire response into the domain series.
 *
 * Returns null when the payload cannot be represented truthfully (unknown range,
 * unparseable timestamps, or no buckets), so callers can fail the refresh instead
 * of persisting a chart that lies.
 */
fun ActivityTimeseriesResponseDto.toDomainOrNull(): TrafficSeries? {
    val domainRange = TrafficRange.entries.firstOrNull { it.apiValue == range } ?: return null
    val generatedAtMillis = parseIsoInstantMillis(generatedAt) ?: return null
    if (buckets.isEmpty()) return null

    val mapped = buckets.mapNotNull { dto ->
        val startMillis = parseIsoInstantMillis(dto.start) ?: return@mapNotNull null
        TrafficBucket(
            startLocal = dto.start,
            startEpochMillis = startMillis,
            total = dto.total.coerceAtLeast(0),
            blocked = dto.blocked.coerceAtLeast(0),
            allowed = dto.allowed.coerceAtLeast(0)
        )
    }
    if (mapped.size != buckets.size) return null

    return TrafficSeries(
        range = domainRange,
        bucket = bucket,
        timezone = tz,
        generatedAtMillis = generatedAtMillis,
        totals = TrafficTotals(
            total = totals.total.coerceAtLeast(0),
            blocked = totals.blocked.coerceAtLeast(0),
            allowed = totals.allowed.coerceAtLeast(0)
        ),
        buckets = mapped.sortedBy { it.startEpochMillis }
    )
}
