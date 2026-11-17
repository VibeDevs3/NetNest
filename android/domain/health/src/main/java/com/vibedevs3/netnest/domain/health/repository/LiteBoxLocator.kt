package com.vibedevs3.netnest.domain.health.repository

import com.vibedevs3.netnest.domain.health.model.DiscoveredBox

/**
 * Finds a NetNest Lite appliance that has finished Wi-Fi provisioning and is
 * therefore reachable from the home network.
 *
 * Used by the post-provisioning hand-off, where mDNS alone is not trustworthy:
 * a freshly rebooted ESP32 may not have published yet, and its `*.local` name
 * can collide with the NetNest One appliance. The locator therefore combines
 * the mDNS hostname, the phone's LAN sweep, and the appliance's own
 * `system/info` payload (`flavor == "esp32"`, `is_setup_mode == false`).
 */
interface LiteBoxLocator {

    /**
     * Locates a provisioned NetNest Lite box.
     *
     * @param excludeBaseUrls Endpoints that must not be returned (typically the
     *   currently configured NetNest One box), compared by normalized endpoint.
     * @param timeoutMs Overall budget for the search.
     */
    suspend fun locateProvisionedLite(
        excludeBaseUrls: Set<String> = emptySet(),
        timeoutMs: Long = DEFAULT_TIMEOUT_MS
    ): Result<DiscoveredBox>

    /** Hostname the Lite appliance publishes once it joins the home network. */
    val liteMdnsHostname: String
        get() = "netnest-lite.local"

    companion object {
        const val DEFAULT_TIMEOUT_MS = 60_000L
    }
}
