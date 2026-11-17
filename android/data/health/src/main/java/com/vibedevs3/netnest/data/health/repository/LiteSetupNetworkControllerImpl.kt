package com.vibedevs3.netnest.data.health.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.net.wifi.WifiNetworkSpecifier
import android.net.wifi.WifiNetworkSuggestion
import android.os.Build
import com.vibedevs3.netnest.domain.health.repository.LiteSetupNetworkController
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.net.Inet4Address
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

/**
 * Real Android Wi-Fi plumbing for NetNest Lite provisioning.
 *
 * Joining the open `NetNest-Lite-Setup` access point is not enough on a modern
 * phone: the setup AP has no internet, so Android keeps cellular as the default
 * network and every request to `192.168.4.1` silently leaves over mobile data.
 * This controller therefore binds the whole process to the setup [Network]
 * while provisioning is in flight, then releases it.
 */
@Singleton
class LiteSetupNetworkControllerImpl @Inject constructor(
    @param:ApplicationContext private val context: Context
) : LiteSetupNetworkController {

    private val connectivityManager: ConnectivityManager? =
        context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    private val wifiManager: WifiManager? =
        context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager

    @Volatile
    private var setupNetwork: Network? = null

    @Volatile
    private var setupCallback: ConnectivityManager.NetworkCallback? = null

    override suspend fun joinSetupAccessPoint(timeoutMs: Long): Result<Unit> {
        val cm = connectivityManager
            ?: return Result.failure(IllegalStateException("Connectivity service is unavailable"))

        // Drop any previous request so repeated taps cannot stack callbacks.
        releaseSetupAccessPoint()

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return Result.failure(
                UnsupportedOperationException("Automatic setup access point join requires Android 10 or newer")
            )
        }

        val specifier = WifiNetworkSpecifier.Builder()
            .setSsid(setupSsid)
            .build()

        val request = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            .removeCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .setNetworkSpecifier(specifier)
            .build()

        return withTimeoutOrNull(timeoutMs) {
            suspendCancellableCoroutine<Result<Unit>> { continuation ->
                val callback = object : ConnectivityManager.NetworkCallback() {
                    override fun onAvailable(network: Network) {
                        setupNetwork = network
                        val bound = runCatching { cm.bindProcessToNetwork(network) }.getOrDefault(false)
                        if (continuation.isActive) {
                            if (bound) {
                                continuation.resume(Result.success(Unit))
                            } else {
                                continuation.resume(
                                    Result.failure(
                                        IllegalStateException("Could not route app traffic through the setup access point")
                                    )
                                )
                            }
                        }
                    }

                    override fun onUnavailable() {
                        setupNetwork = null
                        if (continuation.isActive) {
                            continuation.resume(
                                Result.failure(
                                    IllegalStateException("Setup access point '$setupSsid' was not found")
                                )
                            )
                        }
                    }

                    override fun onLost(network: Network) {
                        if (setupNetwork == network) {
                            setupNetwork = null
                            runCatching { cm.bindProcessToNetwork(null) }
                        }
                    }
                }

                setupCallback = callback
                runCatching {
                    cm.requestNetwork(request, callback, timeoutMs.toInt())
                }.onFailure { error ->
                    setupCallback = null
                    if (continuation.isActive) {
                        continuation.resume(Result.failure(error))
                    }
                }

                continuation.invokeOnCancellation {
                    releaseSetupAccessPoint()
                }
            }
        } ?: run {
            releaseSetupAccessPoint()
            Result.failure(
                IllegalStateException("Timed out joining the NetNest Lite setup network")
            )
        }
    }

    override fun releaseSetupAccessPoint() {
        val cm = connectivityManager
        val callback = setupCallback
        setupCallback = null
        setupNetwork = null
        if (callback != null) {
            runCatching { cm?.unregisterNetworkCallback(callback) }
        }
        runCatching { cm?.bindProcessToNetwork(null) }
    }

    override fun isBoundToSetupAccessPoint(): Boolean = setupNetwork != null

    override fun currentWifiSsid(): String? {
        val cm = connectivityManager ?: return null
        // Preferred on API 29+: transport info never exposes other apps' data and
        // works with NEARBY_WIFI_DEVICES on Android 13+ without location access.
        runCatching {
            val active = cm.activeNetwork ?: return@runCatching null
            val capabilities = cm.getNetworkCapabilities(active) ?: return@runCatching null
            if (!capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) return@runCatching null
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                (capabilities.transportInfo as? WifiInfo)?.ssid?.trim('"')?.takeIf { it.isNotBlank() }
            } else {
                null
            }
        }.getOrNull()?.let { return it }

        @Suppress("DEPRECATION")
        return runCatching {
            wifiManager?.connectionInfo?.ssid?.trim('"')?.takeIf { it.isNotBlank() && it != "<unknown ssid>" }
        }.getOrNull()
    }

    override fun setupAccessPointBaseUrl(): String =
        "http://${LiteSetupNetworkController.SETUP_AP_IP}:80/api/v1/"

    override fun suggestHomeNetwork(ssid: String, password: String) {
        if (ssid.isBlank() || Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        val manager = wifiManager ?: return
        runCatching {
            val builder = WifiNetworkSuggestion.Builder().setSsid(ssid)
            if (password.isNotEmpty()) {
                builder.setWpa2Passphrase(password)
            }
            manager.addNetworkSuggestions(listOf(builder.build()))
        }
    }

    override suspend fun awaitHomeNetwork(timeoutMs: Long): Boolean {
        val cm = connectivityManager ?: return false
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            val onHomeWifi = runCatching {
                val active = cm.activeNetwork
                val capabilities = active?.let { cm.getNetworkCapabilities(it) }
                capabilities != null &&
                    capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) &&
                    capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            }.getOrDefault(false)
            if (onHomeWifi) return true
            delay(500)
        }
        return false
    }

    override fun lanHosts(): List<String> = buildList {
        val cm = connectivityManager ?: return@buildList
        val wifiLink = findWifiLinkProperties(cm) ?: return@buildList
        val localAddress = wifiLink.linkAddresses
            .map { it.address }
            .filterIsInstance<Inet4Address>()
            .firstOrNull { !it.isLoopbackAddress } ?: return@buildList

        val octets = localAddress.address.map { it.toInt() and 0xFF }
        if (octets.size != 4) return@buildList
        val self = octets[3]
        for (host in 1..254) {
            if (host == self) continue
            add("${octets[0]}.${octets[1]}.${octets[2]}.$host")
        }
    }

    @Suppress("DEPRECATION") // allNetworks is still the only way to enumerate Wi-Fi links with IPv4 info.
    private fun findWifiLinkProperties(cm: ConnectivityManager): LinkProperties? {
        val networks = runCatching { cm.allNetworks }.getOrNull().orEmpty()
        for (network in networks) {
            val capabilities = runCatching { cm.getNetworkCapabilities(network) }.getOrNull() ?: continue
            if (!capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) continue
            val link = runCatching { cm.getLinkProperties(network) }.getOrNull() ?: continue
            val hasIpv4 = link.linkAddresses.any { it.address is Inet4Address && !it.address.isLoopbackAddress }
            if (hasIpv4) return link
        }
        return null
    }
}
