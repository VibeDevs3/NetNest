package com.vibedevs3.netnest.domain.health.repository

/**
 * Owns the phone-side Wi-Fi plumbing required to provision a NetNest Lite box.
 *
 * A NetNest Lite that has never been provisioned only exists as an open setup
 * access point ([SETUP_SSID]). It is unreachable from the home network, so the
 * app has to join that AP, bind its own process to it (otherwise cellular keeps
 * hijacking requests to `192.168.4.1`), provision the box, and then hand the
 * phone back to the home network.
 */
interface LiteSetupNetworkController {

    /** SSID broadcast by a NetNest Lite appliance that still needs Wi-Fi setup. */
    val setupSsid: String
        get() = SETUP_SSID

    /**
     * Asks the platform to join the NetNest Lite setup access point and binds
     * process traffic to it.
     *
     * On Android 10+ the system shows its own "connect to device" confirmation
     * sheet; the user must accept it. Returns a failure when the AP is not in
     * range, the user declines, or the join times out.
     */
    suspend fun joinSetupAccessPoint(timeoutMs: Long = DEFAULT_JOIN_TIMEOUT_MS): Result<Unit>

    /**
     * Releases the setup access point and restores the phone's default network
     * routing. Safe to call when no setup network is held.
     */
    fun releaseSetupAccessPoint()

    /** True while process traffic is still bound to the setup access point. */
    fun isBoundToSetupAccessPoint(): Boolean

    /**
     * SSID of the Wi-Fi network the phone is currently associated with, or null
     * when it cannot be determined (permissions denied / not on Wi-Fi).
     */
    fun currentWifiSsid(): String?

    /** Base URL of the Lite setup hotspot while joined to it. */
    fun setupAccessPointBaseUrl(): String

    /**
     * Registers the just-provisioned home network as a suggestion so Android
     * re-joins it automatically once the setup AP is released. Best effort and
     * a no-op on platforms that do not support suggestions.
     */
    fun suggestHomeNetwork(ssid: String, password: String)

    /**
     * Suspends until the phone is back on a validated Wi-Fi network, i.e. the
     * home network after the setup AP is released.
     *
     * @return true when a Wi-Fi network with internet capability is available
     * before [timeoutMs] elapses.
     */
    suspend fun awaitHomeNetwork(timeoutMs: Long = DEFAULT_HOME_TIMEOUT_MS): Boolean

    /**
     * IPv4 addresses on the phone's current /24 LAN, excluding the phone itself
     * and the network/broadcast addresses. Empty when not on a usable Wi-Fi LAN.
     */
    fun lanHosts(): List<String>

    companion object {
        const val SETUP_SSID = "NetNest-Lite-Setup"
        const val SETUP_AP_IP = "192.168.4.1"
        const val DEFAULT_JOIN_TIMEOUT_MS = 25_000L
        const val DEFAULT_HOME_TIMEOUT_MS = 30_000L
    }
}

/** Probe helper so callers can branch on "is this the Lite setup hotspot?" without string literals. */
fun String.isLiteSetupAccessPointUrl(): Boolean =
    contains(LiteSetupNetworkController.SETUP_AP_IP, ignoreCase = true)
