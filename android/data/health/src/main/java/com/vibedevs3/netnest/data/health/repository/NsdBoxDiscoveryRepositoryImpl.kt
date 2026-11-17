package com.vibedevs3.netnest.data.health.repository

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import com.vibedevs3.netnest.domain.health.model.DiscoveredBox
import com.vibedevs3.netnest.domain.health.repository.BoxDiscoveryRepository
import com.vibedevs3.netnest.domain.health.repository.DiscoveryState
import com.vibedevs3.netnest.domain.health.repository.HealthRepository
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
    private val healthRepository: HealthRepository
) : BoxDiscoveryRepository {

    companion object {
        const val SERVICE_TYPE = "_netnest._tcp"
        const val DISCOVERY_TIMEOUT_MS = 12_000L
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

        val discoveryListener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String?) {
                isDiscoveryActive = true
            }

            override fun onServiceFound(serviceInfo: NsdServiceInfo?) {
                if (serviceInfo == null) return

                val resolveListener = object : NsdManager.ResolveListener {
                    override fun onResolveFailed(serviceInfo: NsdServiceInfo?, errorCode: Int) {
                        // Service couldn't be resolved, ignore gracefully
                    }

                    override fun onServiceResolved(resolvedInfo: NsdServiceInfo?) {
                        if (resolvedInfo == null) return
                        val host = resolvedInfo.host?.hostAddress ?: return
                        val port = resolvedInfo.port
                        if (port <= 0) return

                        // Extract Avahi TXT records if present
                        val apiPath = try {
                            resolvedInfo.attributes["api"]?.let { bytes ->
                                String(bytes, Charsets.UTF_8).trim()
                            }
                        } catch (_: Exception) {
                            null
                        } ?: "/api/v1"
                        val formattedApiPath = apiPath.trim().removePrefix("/").let { if (it.isEmpty()) "" else "$it/" }
                        val candidateBaseUrl = "http://$host:$port/$formattedApiPath"

                        val txtName = txtAttribute(resolvedInfo, "name")
                        val txtModel = txtAttribute(resolvedInfo, "model")
                        val serviceName = txtName ?: resolvedInfo.serviceName ?: "NetNest One"

                        // Validate with real health check using structured concurrency
                        this@callbackFlow.launch(Dispatchers.IO) {
                            val probeResult = healthRepository.probeHealth(candidateBaseUrl)
                            if (probeResult.isSuccess && probeResult.getOrNull()?.isHealthy == true) {
                                val discovered = DiscoveredBox(
                                    serviceName = serviceName,
                                    hostAddress = host,
                                    port = port,
                                    baseUrl = candidateBaseUrl,
                                    isVerified = true,
                                    model = txtModel
                                )
                                discoveredMap[candidateBaseUrl] = discovered
                                trySend(DiscoveryState.Results(discoveredMap.values.toList()))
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
                trySend(DiscoveryState.Error("Discovery start failed with error code: $errorCode"))
                close()
            }

            override fun onStopDiscoveryFailed(serviceType: String?, errorCode: Int) {
                isDiscoveryActive = false
            }
        }

        try {
            nsdManager.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, discoveryListener)
        } catch (e: Exception) {
            trySend(DiscoveryState.Error("Failed to initiate discovery: ${e.message}"))
            close()
            return@callbackFlow
        }

        // Parallel Worker 1: Direct SoftAP Gateway Probe (when phone is connected to NetNest-Lite-Setup)
        val softApJob = launch(Dispatchers.IO) {
            val startTime = System.currentTimeMillis()
            val probeCandidates = listOf(
                "http://192.168.4.1/api/v1/",
                "http://192.168.4.1:80/api/v1/",
                "http://192.168.4.1:8000/api/v1/"
            )
            while (System.currentTimeMillis() - startTime < DISCOVERY_TIMEOUT_MS) {
                var found = false
                for (url in probeCandidates) {
                    try {
                        val probeResult = healthRepository.probeHealth(url)
                        if (probeResult.isSuccess && probeResult.getOrNull()?.isHealthy == true) {
                            val discovered = DiscoveredBox(
                                serviceName = "NetNest Lite",
                                hostAddress = "192.168.4.1",
                                port = 80,
                                baseUrl = url,
                                isVerified = true,
                                model = "NetNest Lite"
                            )
                            discoveredMap[url] = discovered
                            trySend(DiscoveryState.Results(discoveredMap.values.toList()))
                            found = true
                            break
                        }
                    } catch (_: Exception) {
                        // SoftAP unreachable on this interface, continue polling
                    }
                }
                if (found) break
                delay(1500)
            }
        }

        // Parallel Worker 2: Nearby Wi-Fi Hotspot Detection (checks if NetNest-Lite-Setup beacon is present)
        val wifiScanJob = launch(Dispatchers.IO) {
            try {
                val currentSsid = wifiManager?.connectionInfo?.ssid?.trim('"') ?: ""
                val isConnectedToSetupAp = currentSsid.contains("NetNest", ignoreCase = true)
                val nearbyNetNestAp = try {
                    wifiManager?.scanResults?.firstOrNull { scan ->
                        val ssid = scan.SSID ?: ""
                        ssid.startsWith("NetNest-Lite", ignoreCase = true) || ssid.contains("NetNest", ignoreCase = true)
                    }
                } catch (_: Exception) {
                    null
                }

                if (nearbyNetNestAp != null || isConnectedToSetupAp) {
                    val softApUrl = "http://192.168.4.1/api/v1/"
                    val serviceName = if (isConnectedToSetupAp) "NetNest Lite" else (nearbyNetNestAp?.SSID ?: "NetNest Lite")
                    if (!discoveredMap.containsKey(softApUrl)) {
                        val discovered = DiscoveredBox(
                            serviceName = serviceName,
                            hostAddress = "192.168.4.1",
                            port = 80,
                            baseUrl = softApUrl,
                            isVerified = isConnectedToSetupAp,
                            model = "NetNest Lite"
                        )
                        discoveredMap[softApUrl] = discovered
                        trySend(DiscoveryState.Results(discoveredMap.values.toList()))
                    }
                }
            } catch (_: Exception) {
                // Ignore Wi-Fi permission restrictions gracefully
            }
        }

        // Launch timeout to finalize scan and deliver completed results
        val timeoutJob = launch(Dispatchers.IO) {
            delay(DISCOVERY_TIMEOUT_MS)
            trySend(DiscoveryState.Results(discoveredMap.values.toList()))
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

    private fun txtAttribute(info: NsdServiceInfo, key: String): String? = try {
        info.attributes[key]?.let { bytes ->
            String(bytes, Charsets.UTF_8).trim()
        }?.ifBlank { null }
    } catch (_: Exception) {
        null
    }
}
