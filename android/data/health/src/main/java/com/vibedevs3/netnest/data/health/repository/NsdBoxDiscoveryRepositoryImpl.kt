package com.vibedevs3.netnest.data.health.repository

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import com.vibedevs3.netnest.domain.health.model.DiscoveredBox
import com.vibedevs3.netnest.domain.health.repository.BoxDiscoveryRepository
import com.vibedevs3.netnest.domain.health.repository.DiscoveryState
import com.vibedevs3.netnest.domain.health.repository.HealthRepository
import com.vibedevs3.netnest.domain.health.repository.LiteSetupNetworkController
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NsdBoxDiscoveryRepositoryImpl @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val healthRepository: HealthRepository,
    private val networkController: LiteSetupNetworkController
) : BoxDiscoveryRepository {

    companion object {
        const val SERVICE_TYPE = "_netnest._tcp"
        const val DISCOVERY_TIMEOUT_MS = 12_000L

        private const val FAILURE_ALREADY_ACTIVE = 3
        private const val MAX_START_RETRIES = 2
        private const val SOFT_AP_PROBE_TIMEOUT_MS = 700L
        private const val SOFT_AP_PROBE_ROUNDS = 4
    }

    override fun discoverBoxes(): Flow<DiscoveryState> = callbackFlow {
        val nsdManager = context.getSystemService(Context.NSD_SERVICE) as? NsdManager
        if (nsdManager == null) {
            trySend(DiscoveryState.Error("Network service discovery is not supported on this device"))
            close()
            return@callbackFlow
        }

        val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        val multicastLock = wifiManager?.createMulticastLock("NetNestNsdMulticastLock")?.apply {
            setReferenceCounted(true)
            try {
                acquire()
            } catch (_: Exception) {
                // Best-effort acquire
            }
        }

        trySend(DiscoveryState.Scanning)

        val discoveredMap = ConcurrentHashMap<String, DiscoveredBox>()
        var isDiscoveryActive = false
        var startAttempts = 0

        fun publish(box: DiscoveredBox) {
            discoveredMap[box.baseUrl] = box
            trySend(DiscoveryState.Results(discoveredMap.values.toList()))
        }

        // The listener needs to reference itself when retrying a failed start,
        // so it is declared lateinit and assigned immediately below.
        lateinit var discoveryListener: NsdManager.DiscoveryListener
        discoveryListener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String?) {
                isDiscoveryActive = true
            }

            @Suppress("DEPRECATION") // resolveService is the only NSD resolution API on supported levels.
            override fun onServiceFound(serviceInfo: NsdServiceInfo?) {
                if (serviceInfo == null) return

                val resolveListener = object : NsdManager.ResolveListener {
                    override fun onResolveFailed(serviceInfo: NsdServiceInfo?, errorCode: Int) {
                        // Service couldn't be resolved, ignore gracefully
                    }

                    @Suppress("DEPRECATION") // NsdServiceInfo.host is required to build the LAN URL.
                    override fun onServiceResolved(resolvedInfo: NsdServiceInfo?) {
                        if (resolvedInfo == null) return
                        val host = resolvedInfo.host?.hostAddress ?: return
                        val port = resolvedInfo.port
                        if (port <= 0) return

                        // Extract Avahi TXT records if present
                        val apiPath = txtAttribute(resolvedInfo, "api") ?: "/api/v1"
                        val formattedApiPath = apiPath.trim().removePrefix("/").let { if (it.isEmpty()) "" else "$it/" }
                        val candidateBaseUrl = "http://$host:$port/$formattedApiPath"

                        val txtName = txtAttribute(resolvedInfo, "name")
                        val txtModel = txtAttribute(resolvedInfo, "model")
                        val serviceName = txtName ?: resolvedInfo.serviceName ?: "NetNest Box"

                        // Validate with real health check using structured concurrency
                        this@callbackFlow.launch(Dispatchers.IO) {
                            val probeResult = healthRepository.probeHealthFast(
                                candidateBaseUrl,
                                timeoutMs = 2_000L
                            )
                            if (probeResult.isSuccess && probeResult.getOrNull()?.isHealthy == true) {
                                publish(
                                    DiscoveredBox(
                                        serviceName = serviceName,
                                        hostAddress = host,
                                        port = port,
                                        baseUrl = candidateBaseUrl,
                                        isVerified = true,
                                        model = txtModel
                                    )
                                )
                            }
                        }
                    }
                }

                try {
                    nsdManager.resolveService(serviceInfo, resolveListener)
                } catch (_: Exception) {
                    // Ignore concurrent resolve conflicts on legacy platforms
                }
            }

            override fun onServiceLost(serviceInfo: NsdServiceInfo?) {
                if (serviceInfo == null) return
                // Check if any matching discovered box was removed
                val removed = discoveredMap.values.find { it.serviceName == serviceInfo.serviceName }
                if (removed != null) {
                    discoveredMap.remove(removed.baseUrl)
                    trySend(DiscoveryState.Results(discoveredMap.values.toList()))
                }
            }

            override fun onDiscoveryStopped(serviceType: String?) {
                isDiscoveryActive = false
            }

            override fun onStartDiscoveryFailed(serviceType: String?, errorCode: Int) {
                isDiscoveryActive = false
                // A previous session may still be tearing down; retry briefly
                // instead of surfacing a dead-end error to the parent.
                if (errorCode == FAILURE_ALREADY_ACTIVE && startAttempts < MAX_START_RETRIES) {
                    startAttempts++
                    this@callbackFlow.launch(Dispatchers.IO) {
                        delay(700)
                        startDiscovery(nsdManager, discoveryListener)
                    }
                    return
                }
                trySend(DiscoveryState.Error("Discovery start failed with error code: $errorCode"))
                close()
            }

            override fun onStopDiscoveryFailed(serviceType: String?, errorCode: Int) {
                isDiscoveryActive = false
            }
        }

        try {
            startDiscovery(nsdManager, discoveryListener)
        } catch (e: Exception) {
            trySend(DiscoveryState.Error("Failed to initiate discovery: ${e.message}"))
            close()
            return@callbackFlow
        }

        // Worker 1: NetNest Lite setup hotspot (phone joined 'NetNest-Lite-Setup').
        // The ESP32 always serves plain HTTP on port 80, so only that port is probed
        // and short timeouts keep the 12 second budget intact.
        val softApJob = launch(Dispatchers.IO) {
            val gateway = setupGatewayAddress()
            val candidates = linkedSetOf(networkController.setupAccessPointBaseUrl())
            if (gateway != null) candidates += "http://$gateway:80/api/v1/"

            repeat(SOFT_AP_PROBE_ROUNDS) {
                for (url in candidates) {
                    if (discoveredMap.values.any { it.baseUrl == url }) return@launch
                    val probeResult = healthRepository.probeHealthFast(url, SOFT_AP_PROBE_TIMEOUT_MS)
                    if (probeResult.isSuccess && probeResult.getOrNull()?.isHealthy == true) {
                        publish(
                            DiscoveredBox(
                                serviceName = "NetNest Lite",
                                hostAddress = url.substringAfter("://").substringBefore(":"),
                                port = 80,
                                baseUrl = url,
                                isVerified = true,
                                model = "NetNest Lite"
                            )
                        )
                        return@launch
                    }
                }
                delay(1_000)
            }
        }

        // Worker 2: report that a Lite box is broadcasting its setup hotspot, even
        // when the phone is still on the home network. Marked unverified: pairing it
        // joins the access point first.
        @Suppress("DEPRECATION") // WifiManager.scanResults is the compatible cross-version scan API.
        val wifiScanJob = launch(Dispatchers.IO) {
            try {
                val nearbySetupAp = wifiManager?.scanResults?.firstOrNull { scan ->
                    scan.SSID?.startsWith(LiteSetupNetworkController.SETUP_SSID, ignoreCase = true) == true
                } ?: return@launch

                val setupUrl = networkController.setupAccessPointBaseUrl()
                if (!discoveredMap.containsKey(setupUrl)) {
                    publish(
                        DiscoveredBox(
                            serviceName = "NetNest Lite",
                            hostAddress = LiteSetupNetworkController.SETUP_AP_IP,
                            port = 80,
                            baseUrl = setupUrl,
                            isVerified = false,
                            model = "NetNest Lite"
                        )
                    )
                }
            } catch (_: Exception) {
                // Ignore Wi-Fi permission restrictions gracefully
            }
        }

        // Close the flow when the scan window elapses so callers' collectors finish
        // and the NSD session is torn down before the next scan starts.
        val timeoutJob = launch(Dispatchers.IO) {
            delay(DISCOVERY_TIMEOUT_MS)
            trySend(DiscoveryState.Results(discoveredMap.values.toList()))
            close()
        }

        awaitClose {
            timeoutJob.cancel()
            softApJob.cancel()
            wifiScanJob.cancel()
            if (isDiscoveryActive) {
                try {
                    nsdManager.stopServiceDiscovery(discoveryListener)
                } catch (_: Exception) {
                    // Safe cleanup ignore
                }
            }
            if (multicastLock?.isHeld == true) {
                try {
                    multicastLock.release()
                } catch (_: Exception) {
                    // Safe cleanup ignore
                }
            }
        }
    }

    private fun startDiscovery(nsdManager: NsdManager, listener: NsdManager.DiscoveryListener) {
        nsdManager.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
    }

    /**
     * Gateway of the Wi-Fi network the phone is currently on. Used as a second
     * candidate for the Lite setup hotspot (some builds hand out a gateway other
     * than 192.168.4.1).
     */
    private fun setupGatewayAddress(): String? {
        val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        val gateway = try {
            @Suppress("DEPRECATION")
            wifiManager?.dhcpInfo?.gateway ?: 0
        } catch (_: Exception) {
            0
        }
        if (gateway == 0) return null
        return "${gateway and 0xFF}.${(gateway shr 8) and 0xFF}.${(gateway shr 16) and 0xFF}.${(gateway shr 24) and 0xFF}"
    }

    private fun txtAttribute(info: NsdServiceInfo, key: String): String? = try {
        info.attributes[key]?.let { bytes ->
            String(bytes, Charsets.UTF_8).trim()
        }?.ifBlank { null }
    } catch (_: Exception) {
        null
    }
}
