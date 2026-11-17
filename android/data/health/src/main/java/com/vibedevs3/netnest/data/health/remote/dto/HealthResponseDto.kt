package com.vibedevs3.netnest.data.health.remote.dto

import com.vibedevs3.netnest.domain.health.model.BoxHealth
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class HealthResponseDto(
    @SerialName("status") val status: String,
    @SerialName("timestamp") val timestamp: String? = null,
    @SerialName("services") val services: ServiceStatusDto? = null,
    @SerialName("api") val directApi: String? = null,
    @SerialName("database") val directDatabase: String? = null,
    @SerialName("dns_engine") val directDnsEngine: String? = null,
    @SerialName("activity_sync") val directActivitySync: String? = null,
    @SerialName("filtering_enabled") val filteringEnabled: Boolean? = null,
    @SerialName("name") val name: String? = null,
    @SerialName("model") val model: String? = null,
    @SerialName("flavor") val flavor: String? = null,
    @SerialName("is_setup_mode") val isSetupMode: Boolean? = null,
    @SerialName("wifi_connected") val wifiConnected: Boolean? = null
) {
    fun toDomain(): BoxHealth {
        return BoxHealth(
            status = status,
            api = directApi ?: services?.api ?: "unknown",
            database = directDatabase ?: services?.database ?: "unknown",
            dnsEngine = directDnsEngine ?: services?.dnsEngine ?: "unknown",
            activitySync = directActivitySync ?: services?.activitySync ?: "unknown",
            filteringEnabled = filteringEnabled ?: true,
            model = model ?: name,
            flavor = flavor,
            isSetupMode = isSetupMode ?: (wifiConnected == false)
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
