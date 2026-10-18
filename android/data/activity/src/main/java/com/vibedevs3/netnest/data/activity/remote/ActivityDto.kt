package com.vibedevs3.netnest.data.activity.remote

import com.vibedevs3.netnest.domain.activity.model.ActivityEvent
import com.vibedevs3.netnest.domain.activity.model.ActivitySummary
import com.vibedevs3.netnest.domain.activity.model.QueryAction
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ActivityEventResponseDto(
    @SerialName("id") val id: Long,
    @SerialName("timestamp") val timestamp: String,
    @SerialName("device_id") val deviceId: Long? = null,
    @SerialName("client_ip") val clientIp: String? = null,
    @SerialName("domain") val domain: String,
    @SerialName("action") val action: String,
    @SerialName("category") val category: String? = null,
    @SerialName("rule_source") val ruleSource: String? = null,
    @SerialName("matched_rule") val matchedRule: String? = null
)

@Serializable
data class ActivitySummaryResponseDto(
    @SerialName("total_queries") val totalQueries: Long,
    @SerialName("blocked_queries") val blockedQueries: Long,
    @SerialName("allowed_queries") val allowedQueries: Long,
    @SerialName("blocked_by_category") val blockedByCategory: Map<String, Int> = emptyMap()
)

@Serializable
data class ActivityClearResponseDto(
    @SerialName("status") val status: String = "success",
    @SerialName("deleted_count") val deletedCount: Int
)


fun ActivityEventResponseDto.toDomain(): ActivityEvent = ActivityEvent(
    id = id,
    timestamp = timestamp,
    deviceId = deviceId,
    clientIp = clientIp,
    domain = domain,
    action = if (action.equals("BLOCK", ignoreCase = true)) QueryAction.BLOCK else QueryAction.ALLOW,
    category = category,
    ruleSource = ruleSource,
    matchedRule = matchedRule
)

fun ActivitySummaryResponseDto.toDomain(): ActivitySummary = ActivitySummary(
    totalQueries = totalQueries,
    blockedQueries = blockedQueries,
    allowedQueries = allowedQueries,
    blockedByCategory = blockedByCategory
)
