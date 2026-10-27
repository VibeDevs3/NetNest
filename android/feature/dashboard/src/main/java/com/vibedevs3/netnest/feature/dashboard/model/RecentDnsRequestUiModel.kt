package com.vibedevs3.netnest.feature.dashboard.model

/**
 * UI representation of a recent DNS query (blocked or allowed).
 * Displayed in the redesigned Home screen live log feed.
 */
data class RecentDnsRequestUiModel(
    val id: Long,
    val domain: String,
    val isBlocked: Boolean,
    val clientOrProfile: String,
    val categoryOrRule: String,
    val formattedTime: String
)
