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

@Serializable
data class AuthStatusDto(
    @SerialName("is_initialized") val isInitialized: Boolean
)

@Serializable
data class PasswordChangeRequest(
    @SerialName("current_password") val currentPassword: String,
    @SerialName("new_password") val newPassword: String
)

interface AuthApi {

    @GET("auth/status")
    suspend fun getStatus(): AuthStatusDto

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

    @retrofit2.http.PUT("auth/password")
    suspend fun changePassword(
        @Body request: PasswordChangeRequest
    ): LoginResponse

    @GET("auth/me")
    suspend fun getMe(): AdminResponseDto

    @POST("auth/logout")
    suspend fun logout(): retrofit2.Response<Unit>
}
