package com.vibedevs3.netnest.feature.activity.model

import androidx.compose.runtime.Immutable
import com.vibedevs3.netnest.core.common.time.NetNestTimeFormat
import com.vibedevs3.netnest.domain.activity.model.ActivityEvent
import com.vibedevs3.netnest.domain.activity.model.ActivitySummary
import com.vibedevs3.netnest.domain.activity.model.QueryAction
import java.time.Instant
import java.time.OffsetDateTime

@Immutable
data class ActivityEventUiModel(
    val id: Long,
    val domain: String,
    val action: QueryAction,
    val isBlocked: Boolean,
    val formattedTime: String,
    val clientInfo: String,
    val category: String?,
    val ruleInfo: String?,
    val repeatCount: Int = 1
)

@Immutable
data class ActivitySummaryUiModel(
    val totalQueries: String,
    val blockedQueries: String,
    val allowedQueries: String,
    val blockRatePercentage: Int,
    val topBlockedCategory: String?
)

enum class ActivityFilterType {
    ALL,
    BLOCKED_ONLY,
    ALLOWED_ONLY
}

@Immutable
data class ChildFilterOption(
    val id: Long?,
    val name: String,
    val avatarResId: Int? = null
)

@Immutable
data class DeviceFilterOption(
    val id: Long?,
    val name: String,
    val category: String? = null
)

sealed interface ClearActivityScope {
    data object All : ClearActivityScope
    data class Profile(val profileId: Long, val profileName: String) : ClearActivityScope
    data class Device(val deviceId: Long, val deviceName: String) : ClearActivityScope
}


fun ActivityEvent.toUiModel(deviceNameResolver: ((deviceId: Long?, clientIp: String?) -> String?)? = null): ActivityEventUiModel {
    val isBlocked = action == QueryAction.BLOCK
    val formattedTime = formatTimestamp(timestamp)
    val resolvedName = deviceNameResolver?.invoke(deviceId, clientIp)
    val clientInfo = resolvedName?.takeIf { it.isNotBlank() }
        ?: deviceId?.let { "Device #$it" }
        ?: clientIp?.takeIf { it.isNotBlank() }?.let { "Device ($it)" }
        ?: "Unknown Device"
    val ruleInfo = when {
        !matchedRule.isNullOrBlank() -> matchedRule
        !ruleSource.isNullOrBlank() -> ruleSource
        else -> null
    }

    return ActivityEventUiModel(
        id = id,
        domain = domain,
        action = action,
        isBlocked = isBlocked,
        formattedTime = formattedTime,
        clientInfo = clientInfo,
        category = category?.takeIf { it.isNotBlank() },
        ruleInfo = ruleInfo,
        repeatCount = 1
    )
}

private data class MutableEventAggregate(
    val id: Long,
    val domain: String,
    val action: QueryAction,
    val isBlocked: Boolean,
    val formattedTime: String,
    val clientInfo: String,
    var category: String?,
    var ruleInfo: String?,
    var repeatCount: Int = 1,
    val epochSeconds: Long
)

/**
 * Aggregates rapid-fire repeated blocked DNS queries from apps (e.g. ad networks retrying
 * 20-50 times in the same second) into a single consolidated threat event card with a repeatCount.
 */
fun List<ActivityEvent>.toAggregatedUiModels(
    deviceNameResolver: ((deviceId: Long?, clientIp: String?) -> String?)? = null
): List<ActivityEventUiModel> {
    if (isEmpty()) return emptyList()

    val aggregates = mutableListOf<MutableEventAggregate>()

    for (event in this) {
        val uiModel = event.toUiModel(deviceNameResolver)
        val eventEpoch = parseIsoToEpochSeconds(event.timestamp)

        // Find if this event belongs to an existing recent burst (within 60s) for the same domain and client
        val existing = aggregates.firstOrNull { candidate ->
            candidate.domain.equals(uiModel.domain, ignoreCase = true) &&
            candidate.clientInfo == uiModel.clientInfo &&
            Math.abs(candidate.epochSeconds - eventEpoch) <= 60
        }

        if (existing != null) {
            existing.repeatCount += 1
            if (existing.category == null && uiModel.category != null) {
                existing.category = uiModel.category
            }
            if (existing.ruleInfo == null && uiModel.ruleInfo != null) {
                existing.ruleInfo = uiModel.ruleInfo
            }
        } else {
            aggregates.add(
                MutableEventAggregate(
                    id = uiModel.id,
                    domain = uiModel.domain,
                    action = uiModel.action,
                    isBlocked = uiModel.isBlocked,
                    formattedTime = uiModel.formattedTime,
                    clientInfo = uiModel.clientInfo,
                    category = uiModel.category,
                    ruleInfo = uiModel.ruleInfo,
                    repeatCount = 1,
                    epochSeconds = eventEpoch
                )
            )
        }
    }

    return aggregates.map {
        ActivityEventUiModel(
            id = it.id,
            domain = it.domain,
            action = it.action,
            isBlocked = it.isBlocked,
            formattedTime = it.formattedTime,
            clientInfo = it.clientInfo,
            category = it.category,
            ruleInfo = it.ruleInfo,
            repeatCount = it.repeatCount
        )
    }
}

private fun parseIsoToEpochSeconds(raw: String): Long {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return 0L
    return try {
        OffsetDateTime.parse(trimmed).toEpochSecond()
    } catch (_: Exception) {
        try {
            Instant.parse(trimmed).epochSecond
        } catch (_: Exception) {
            0L
        }
    }
}

fun ActivitySummary.toUiModel(): ActivitySummaryUiModel {
    val topCategory = blockedByCategory.maxByOrNull { it.value }?.key

    return ActivitySummaryUiModel(
        totalQueries = totalQueries.toString(),
        blockedQueries = blockedQueries.toString(),
        allowedQueries = allowedQueries.toString(),
        blockRatePercentage = blockRatePercentage,
        topBlockedCategory = topCategory
    )
}

private fun formatTimestamp(isoTimestamp: String): String {
    // Activity rows are a log: seconds distinguish two events in the same minute.
    // The shared formatter guarantees a 12-hour clock with an AM/PM marker.
    return NetNestTimeFormat.formatIsoClockWithSeconds(isoTimestamp)
}
