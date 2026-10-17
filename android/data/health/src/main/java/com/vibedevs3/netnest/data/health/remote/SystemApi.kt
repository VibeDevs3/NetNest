package com.vibedevs3.netnest.data.health.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PUT

@Serializable
data class FilteringStatusDto(
    @SerialName("filtering_enabled") val filteringEnabled: Boolean
)

@Serializable
data class FilteringUpdateDto(
    @SerialName("enabled") val enabled: Boolean
)

interface SystemApi {
    @GET("system/filtering")
    suspend fun getFilteringStatus(): FilteringStatusDto

    @PUT("system/filtering")
    suspend fun setFilteringStatus(
        @Body request: FilteringUpdateDto
    ): FilteringStatusDto
}
