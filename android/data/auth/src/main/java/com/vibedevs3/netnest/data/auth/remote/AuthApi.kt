package com.vibedevs3.netnest.data.auth.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.POST

@Serializable
data class AdminCreateRequest(
    @SerialName("username") val username: String,
    @SerialName("password") val password: String
)

@Serializable
data class AdminResponseDto(
    @SerialName("id") val id: Int,
    @SerialName("username") val username: String
)

@Serializable
data class LoginResponse(
    @SerialName("access_token") val accessToken: String,
    @SerialName("token_type") val tokenType: String = "bearer"
)

interface AuthApi {

    @POST("auth/setup")
    suspend fun setup(
        @Body request: AdminCreateRequest
    ): AdminResponseDto

    @FormUrlEncoded
    @POST("auth/login")
    suspend fun login(
        @Field("username") username: String,
        @Field("password") password: String
    ): LoginResponse

    @GET("auth/me")
    suspend fun getMe(): AdminResponseDto
}
