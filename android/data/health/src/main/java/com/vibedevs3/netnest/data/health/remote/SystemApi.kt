package com.vibedevs3.netnest.data.health.remote

import com.vibedevs3.netnest.domain.health.model.BoxSystemInfo
import com.vibedevs3.netnest.domain.health.model.FilteringState
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT

@Serializable
data class FilteringStatusDto(
    @SerialName("filtering_enabled") val filteringEnabled: Boolean,
    @SerialName("paused_until") val pausedUntil: String? = null
) {
    fun toDomain(): FilteringState = FilteringState(
        enabled = filteringEnabled,
        pausedUntil = pausedUntil
    )
}

@Serializable
data class FilteringUpdateDto(
    @SerialName("enabled") val enabled: Boolean
)

@Serializable
data class FilteringPauseRequestDto(
    @SerialName("duration_minutes") val durationMinutes: Int
)

@Serializable
data class SystemInfoDto(
    @SerialName("box_name") val boxName: String,
    @SerialName("box_model") val boxModel: String = "NetNest One",
    @SerialName("firmware_version") val firmwareVersion: String = "1.0.0",
    @SerialName("lan_ip") val lanIp: String? = null,
    @SerialName("dns_port") val dnsPort: Int = 53,
    @SerialName("dns_engine_version") val dnsEngineVersion: String? = null,
    @SerialName("dns_latency_ms") val dnsLatencyMs: Int? = null,
    @SerialName("filtering_enabled") val filteringEnabled: Boolean,
    @SerialName("filtering_paused_until") val filteringPausedUntil: String? = null,
    @SerialName("last_activity_sync_at") val lastActivitySyncAt: String? = null
) {
    fun toDomain(): BoxSystemInfo = BoxSystemInfo(
        boxName = boxName,
        lanIp = lanIp,
        dnsPort = dnsPort,
        dnsEngineVersion = dnsEngineVersion,
        dnsLatencyMs = dnsLatencyMs,
        filtering = FilteringState(
            enabled = filteringEnabled,
            pausedUntil = filteringPausedUntil
        ),
        lastActivitySyncAt = lastActivitySyncAt,
        boxModel = boxModel,
        firmwareVersion = firmwareVersion
    )
}

interface SystemApi {
    @GET("system/filtering")
    suspend fun getFilteringStatus(): FilteringStatusDto

    @PUT("system/filtering")
    suspend fun setFilteringStatus(
        @Body request: FilteringUpdateDto
    ): FilteringStatusDto

    @POST("system/filtering/pause")
    suspend fun pauseFiltering(
        @Body request: FilteringPauseRequestDto
    ): FilteringStatusDto

    @POST("system/filtering/resume")
    suspend fun resumeFiltering(): FilteringStatusDto

    @GET("system/info")
    suspend fun getSystemInfo(): SystemInfoDto

    @POST("system/factory-reset")
    suspend fun factoryReset(): FactoryResetResponseDto
}

@Serializable
data class FactoryResetResponseDto(
    @SerialName("success") val success: Boolean,
    @SerialName("message") val message: String = ""
)
