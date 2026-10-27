package com.vibedevs3.netnest.feature.settings.model

import com.vibedevs3.netnest.core.common.time.NetNestTimeFormat
import com.vibedevs3.netnest.domain.health.model.BoxHealth

data class BoxHealthUiModel(
    val status: String,
    val isHealthy: Boolean,
    val apiStatus: String,
    val isApiHealthy: Boolean,
    val databaseStatus: String,
    val isDatabaseHealthy: Boolean,
    val dnsEngineStatus: String,
    val isDnsEngineHealthy: Boolean,
    val activitySyncStatus: String,
    val isActivitySyncHealthy: Boolean,
    val boxBaseUrl: String,
    val hostAddress: String,
    val latencyMs: Long? = null,
    val lastCheckedFormatted: String
)

fun BoxHealth.toUiModel(boxBaseUrl: String, latencyMs: Long? = null, timestampMillis: Long = System.currentTimeMillis()): BoxHealthUiModel {
    val host = boxBaseUrl
        .removePrefix("http://")
        .removePrefix("https://")
        .trimEnd('/')

    // "Last checked" is an absolute moment, so it keeps the day alongside the clock.
    val formattedTime = NetNestTimeFormat.formatClockAndDate(timestampMillis)

    return BoxHealthUiModel(
        status = status,
        isHealthy = isHealthy,
        apiStatus = api,
        isApiHealthy = api.equals("healthy", ignoreCase = true) || api.equals("ok", ignoreCase = true),
        databaseStatus = database,
        isDatabaseHealthy = database.equals("healthy", ignoreCase = true) || database.equals("ok", ignoreCase = true),
        dnsEngineStatus = dnsEngine,
        isDnsEngineHealthy = isDnsEngineActive,
        activitySyncStatus = activitySync,
        isActivitySyncHealthy = activitySync.equals("healthy", ignoreCase = true) || activitySync.equals("ok", ignoreCase = true),
        boxBaseUrl = boxBaseUrl,
        hostAddress = host,
        latencyMs = latencyMs,
        lastCheckedFormatted = formattedTime
    )
}
