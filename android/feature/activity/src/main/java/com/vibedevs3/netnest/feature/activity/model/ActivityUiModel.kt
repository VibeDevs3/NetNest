package com.vibedevs3.netnest.feature.activity.model

import androidx.compose.runtime.Immutable
import com.vibedevs3.netnest.domain.activity.model.ActivityEvent
import com.vibedevs3.netnest.domain.activity.model.ActivitySummary
import com.vibedevs3.netnest.domain.activity.model.QueryAction
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@Immutable
data class ActivityEventUiModel(
    val id: Long,
    val domain: String,
    val action: QueryAction,
    val isBlocked: Boolean,
    val formattedTime: String,
    val clientInfo: String,
    val category: String?,
    val ruleInfo: String?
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
    val name: String
)

@Immutable
data class DeviceFilterOption(
    val id: Long?,
    val name: String
)

sealed interface ClearActivityScope {
    data object All : ClearActivityScope
    data class Profile(val profileId: Long, val profileName: String) : ClearActivityScope
    data class Device(val deviceId: Long, val deviceName: String) : ClearActivityScope
}


fun ActivityEvent.toUiModel(): ActivityEventUiModel {
    val isBlocked = action == QueryAction.BLOCK
    val formattedTime = formatTimestamp(timestamp)
    val clientInfo = clientIp?.takeIf { it.isNotBlank() }
        ?: deviceId?.let { "Device #$it" }
        ?: "Unknown Client"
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
        ruleInfo = ruleInfo
    )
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
    return try {
        val instant = Instant.parse(isoTimestamp)
        val formatter = DateTimeFormatter.ofLocalizedTime(FormatStyle.MEDIUM)
            .withLocale(Locale.getDefault())
            .withZone(ZoneId.systemDefault())
        formatter.format(instant)
    } catch (_: Exception) {
        isoTimestamp
    }
}
