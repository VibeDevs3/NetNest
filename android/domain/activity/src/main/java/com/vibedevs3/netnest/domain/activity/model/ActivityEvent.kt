package com.vibedevs3.netnest.domain.activity.model

enum class QueryAction {
    ALLOW,
    BLOCK
}

data class ActivityEvent(
    val id: Long,
    val timestamp: String,
    val deviceId: Long? = null,
    val clientIp: String? = null,
    val domain: String,
    val action: QueryAction,
    val category: String? = null,
    val ruleSource: String? = null,
    val matchedRule: String? = null
)
