package com.vibedevs3.netnest.domain.health.model

/**
 * Domain model representing a candidate NetNest Box discovered on the local network.
 */
data class DiscoveredBox(
    val serviceName: String,
    val hostAddress: String,
    val port: Int,
    val baseUrl: String,
    val isVerified: Boolean = false,
    val model: String? = null
)
