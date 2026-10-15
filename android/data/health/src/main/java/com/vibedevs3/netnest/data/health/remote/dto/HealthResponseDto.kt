package com.vibedevs3.netnest.data.health.remote.dto

import com.vibedevs3.netnest.domain.health.model.BoxHealth
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class HealthResponseDto(
    @SerialName("status") val status: String,
    @SerialName("timestamp") val timestamp: String? = null,
    @SerialName("services") val services: ServiceStatusDto? = null
) {
    fun toDomain(): BoxHealth {
        return BoxHealth(
            status = status,
            api = services?.api ?: "unknown",
            database = services?.database ?: "unknown",
            dnsEngine = services?.dnsEngine ?: "unknown",
            activitySync = services?.activitySync ?: "unknown"
        )
    }
}

@Serializable
data class ServiceStatusDto(
    @SerialName("api") val api: String? = null,
    @SerialName("database") val database: String? = null,
    @SerialName("dns_engine") val dnsEngine: String? = null,
    @SerialName("activity_sync") val activitySync: String? = null
)
