package com.vibedevs3.netnest.domain.activity.model

data class ActivitySummary(
    val totalQueries: Long = 0,
    val blockedQueries: Long = 0,
    val allowedQueries: Long = 0,
    val blockedByCategory: Map<String, Int> = emptyMap()
) {
    val blockRatePercentage: Int
        get() = if (totalQueries > 0) {
            ((blockedQueries * 100) / totalQueries).toInt().coerceIn(0, 100)
        } else {
            0
        }
}
