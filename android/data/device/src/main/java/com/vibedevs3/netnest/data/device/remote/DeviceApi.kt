package com.vibedevs3.netnest.data.device.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

@Serializable
data class DeviceDto(
    val id: Int,
    val name: String,
    @SerialName("custom_name") val customName: String? = null,
    val brand: String? = null,
    val model: String? = null,
    @SerialName("device_category") val deviceCategory: String = "generic",
    @SerialName("confidence_score") val confidenceScore: Float = 0.0f,
    @SerialName("ip_address") val ipAddress: String? = null,
    @SerialName("network_identifier") val networkIdentifier: String,
    @SerialName("profile_id") val profileId: Int? = null,
    @SerialName("override_policy_id") val overridePolicyId: Int? = null,
    val enabled: Boolean,
    @SerialName("last_seen") val lastSeen: String? = null,
    @SerialName("is_online") val isOnline: Boolean = false,
    @SerialName("presence_updated_at") val presenceUpdatedAt: String? = null,
    @SerialName("created_at") val createdAt: String,
    @SerialName("updated_at") val updatedAt: String
)

@Serializable
data class CreateDeviceRequest(
    val name: String,
    @SerialName("network_identifier") val networkIdentifier: String,
    @SerialName("profile_id") val profileId: Int? = null
)

@Serializable
data class DeviceUpdateRequest(
    val name: String? = null,
    @SerialName("custom_name") val customName: String? = null,
    @SerialName("ip_address") val ipAddress: String? = null,
    @SerialName("network_identifier") val networkIdentifier: String? = null,
    @SerialName("profile_id") val profileId: Int? = null,
    @SerialName("override_policy_id") val overridePolicyId: Int? = null,
    val enabled: Boolean? = null
)

interface DeviceApi {
    @GET("devices")
    suspend fun getDevices(): List<DeviceDto>

    @POST("devices/discover")
    suspend fun discoverDevices(): List<DeviceDto>

    @POST("devices")
    suspend fun createDevice(@Body request: CreateDeviceRequest): Response<Unit>


    @retrofit2.http.PUT("devices/{device_id}")
    suspend fun updateDevice(
        @retrofit2.http.Path("device_id") deviceId: Int,
        @Body request: DeviceUpdateRequest
    ): DeviceDto

    @retrofit2.http.DELETE("devices/{device_id}")
    suspend fun deleteDevice(@retrofit2.http.Path("device_id") deviceId: Int): Response<Unit>
}
