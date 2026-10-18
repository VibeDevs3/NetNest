package com.vibedevs3.netnest.feature.dashboard.model

data class RecentBlockedThreatUiModel(
    val id: Long,
    val domain: String,
    val category: String?,
    val formattedTime: String
)
