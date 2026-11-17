package com.vibedevs3.netnest.domain.health.model

/**
 * Domain representation of NetNest Box subsystem health status.
 * Maps to /api/v1/health response.
 */
data class BoxHealth(
    val status: String,
    val api: String,
    val database: String,
    val dnsEngine: String,
    val activitySync: String,
    val filteringEnabled: Boolean = true,
    val model: String? = null,
    val flavor: String? = null,
    val isSetupMode: Boolean = false
) {
    val isHealthy: Boolean
        get() = status.equals("ok", ignoreCase = true) || status.equals("healthy", ignoreCase = true)

    /** True when the appliance reports itself as a NetNest Lite (ESP32) box. */
    val isLiteAppliance: Boolean
        get() = flavor.equals("esp32", ignoreCase = true) ||
            model?.contains("Lite", ignoreCase = true) == true

    val isDnsEngineActive: Boolean
        get() = dnsEngine.equals("healthy", ignoreCase = true) ||
                dnsEngine.equals("ok", ignoreCase = true) ||
                dnsEngine.equals("running", ignoreCase = true) ||
                dnsEngine.equals("active", ignoreCase = true)
}
