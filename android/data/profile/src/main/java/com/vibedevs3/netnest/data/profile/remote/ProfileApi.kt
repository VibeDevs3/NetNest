package com.vibedevs3.netnest.data.profile.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

@Serializable
data class ProfileDto(
    val id: Int,
    val name: String,
    val description: String? = null,
    val enabled: Boolean = true,
    @SerialName("policy_id") val policyId: Int? = null,
    @SerialName("created_at") val createdAt: String,
    @SerialName("updated_at") val updatedAt: String
)

@Serializable
data class ProfileCreateRequest(
    val name: String,
    val description: String? = null,
    val enabled: Boolean = true,
    @SerialName("policy_id") val policyId: Int? = null
)

@Serializable
data class ProfileUpdateRequest(
    val name: String? = null,
    val description: String? = null,
    val enabled: Boolean? = null,
    @SerialName("policy_id") val policyId: Int? = null
)

interface ProfileApi {
    @GET("profiles")
    suspend fun getProfiles(
        @Query("skip") skip: Int = 0,
        @Query("limit") limit: Int = 100
    ): List<ProfileDto>

    @POST("profiles")
    suspend fun createProfile(@Body request: ProfileCreateRequest): ProfileDto

    @GET("profiles/{profile_id}")
    suspend fun getProfile(@Path("profile_id") profileId: Int): ProfileDto

    @PUT("profiles/{profile_id}")
    suspend fun updateProfile(
        @Path("profile_id") profileId: Int,
        @Body request: ProfileUpdateRequest
    ): ProfileDto

    @DELETE("profiles/{profile_id}")
    suspend fun deleteProfile(@Path("profile_id") profileId: Int): Response<Unit>
}
