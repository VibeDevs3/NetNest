package com.vibedevs3.netnest.domain.health.model

/**
 * Domain representation of an available Wi-Fi network discovered by NetNest Lite.
 */
data class AvailableWifiNetwork(
    val ssid: String,
    val rssi: Int = 0,
    val secure: Boolean = true
)
