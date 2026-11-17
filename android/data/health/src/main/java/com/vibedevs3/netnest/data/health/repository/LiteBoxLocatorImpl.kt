package com.vibedevs3.netnest.data.health.repository

import com.vibedevs3.netnest.core.network.BoxUrlValidator
import com.vibedevs3.netnest.domain.health.model.DiscoveredBox
import com.vibedevs3.netnest.domain.health.repository.HealthRepository
import com.vibedevs3.netnest.domain.health.repository.LiteBoxLocator
import com.vibedevs3.netnest.domain.health.repository.LiteSetupNetworkController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Finds a NetNest Lite appliance on the home LAN after Wi-Fi provisioning.
 *
 * Deliberately does not depend on mDNS alone: a fresh ESP32 needs a moment to
 * publish, and its `*.local` name may be shadowed by the NetNest One appliance
 * on the same LAN. The locator asks each reachable candidate for
 * `/api/v1/system/info` and only accepts an appliance that reports
 * `flavor == "esp32"` (or a "Lite" model name) with `is_setup_mode == false`.
 */
@Singleton
class LiteBoxLocatorImpl @Inject constructor(
    private val healthRepository: HealthRepository,
    private val networkController: LiteSetupNetworkController,
    private val json: Json
) : LiteBoxLocator {

    private val infoClient = OkHttpClient.Builder()
        .connectTimeout(1_200, TimeUnit.MILLISECONDS)
        .readTimeout(1_200, TimeUnit.MILLISECONDS)
        .retryOnConnectionFailure(false)
        .build()

    override suspend fun locateProvisionedLite(
        excludeBaseUrls: Set<String>,
        timeoutMs: Long
    ): Result<DiscoveredBox> = withContext(Dispatchers.IO) {
        val excludedHosts = excludeBaseUrls.mapNotNullTo(mutableSetOf()) { BoxUrlValidator.hostOnly(it) }
        val deadline = System.currentTimeMillis() + timeoutMs
        var lastSweep: List<String> = emptyList()

        while (System.currentTimeMillis() < deadline) {
            // Fast path: the appliance advertises a stable hostname once joined.
            val mdnsUrl = "http://${liteMdnsHostname}:80/api/v1/"
            identify(mdnsUrl, excludedHosts)?.let { return@withContext Result.success(it) }

            // Fallback: bounded sweep of the phone's own /24.
            val hosts = networkController.lanHosts().ifEmpty { lastSweep }
            lastSweep = hosts
            for (batch in hosts.chunked(SWEEP_BATCH_SIZE)) {
                val match = coroutineScope {
                    batch
                        .map { host -> async { identify("http://$host:80/api/v1/", excludedHosts) } }
                        .awaitAll()
                        .firstOrNull { it != null }
                }
                if (match != null) return@withContext Result.success(match)
            }

            delay(RETRY_INTERVAL_MS)
        }

        Result.failure(
            IllegalStateException(
                "NetNest Lite did not appear on this network within ${timeoutMs / 1000} seconds"
            )
        )
    }

    /** Returns a [DiscoveredBox] only when the endpoint is a provisioned Lite box. */
    private suspend fun identify(
        candidateBaseUrl: String,
        excludedHosts: Set<String>
    ): DiscoveredBox? {
        val normalized = BoxUrlValidator
            .normalizeAndValidate(candidateBaseUrl)
            .getOrNull() ?: return null
        val host = BoxUrlValidator.hostOnly(normalized) ?: return null
        if (excludedHosts.any { it.equals(host, ignoreCase = true) }) return null

        val health = healthRepository
            .probeHealthFast(normalized, FAST_PROBE_TIMEOUT_MS)
            .getOrNull() ?: return null
        if (!health.isHealthy) return null

        val info = runCatching { fetchSystemInfo(normalized) }.getOrNull() ?: return null
        if (info.isSetupMode) return null
        if (!info.isLite) return null

        return DiscoveredBox(
            serviceName = info.displayName,
            hostAddress = host,
            port = 80,
            baseUrl = normalized,
            isVerified = true,
            model = info.displayName
        )
    }

    private fun fetchSystemInfo(normalizedBaseUrl: String): SystemInfoSnapshot {
        val request = Request.Builder()
            .url("${normalizedBaseUrl}system/info")
            .get()
            .build()
        infoClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("system/info responded ${response.code}")
            }
            val body = response.body?.string().orEmpty()
            val root = json.parseToJsonElement(body).jsonObject
            fun string(key: String): String? = (root[key] as? JsonPrimitive)
                ?.takeIf { it.isString }
                ?.content
                ?.takeIf { it.isNotBlank() }
            fun bool(key: String): Boolean? = (root[key] as? JsonPrimitive)
                ?.content
                ?.toBooleanStrictOrNull()

            return SystemInfoSnapshot(
                name = string("name") ?: string("box_name"),
                model = string("box_model"),
                flavor = string("flavor"),
                isSetupMode = bool("is_setup_mode") == true || bool("wifi_connected") == false
            )
        }
    }

    private data class SystemInfoSnapshot(
        val name: String?,
        val model: String?,
        val flavor: String?,
        val isSetupMode: Boolean
    ) {
        val isLite: Boolean
            get() = flavor?.equals("esp32", ignoreCase = true) == true ||
                name?.contains("Lite", ignoreCase = true) == true ||
                model?.contains("Lite", ignoreCase = true) == true

        val displayName: String
            get() = name?.takeIf { it.isNotBlank() } ?: "NetNest Lite"
    }

    private companion object {
        const val SWEEP_BATCH_SIZE = 32
        const val FAST_PROBE_TIMEOUT_MS = 700L
        const val RETRY_INTERVAL_MS = 1_000L
    }
}
