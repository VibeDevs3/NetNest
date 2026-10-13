package com.vibedevs3.netnest.data.auth.repository

import com.vibedevs3.netnest.data.auth.model.SupabaseProfileDto
import com.vibedevs3.netnest.data.auth.remote.SupabaseProfileApi
import com.vibedevs3.netnest.domain.auth.model.UserProfile
import com.vibedevs3.netnest.domain.auth.repository.CloudAuthRepository
import com.vibedevs3.netnest.domain.auth.repository.UserProfileRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Production implementation of [UserProfileRepository] communicating with Supabase PostgREST.
 * Implements coroutine-native token injection, bounded single 401 force-refresh retry,
 * and empty 200 OK array as missing profile (NotFound).
 */
@Singleton
class UserProfileRepositoryImpl(
    private val supabaseProfileApi: SupabaseProfileApi,
    private val cloudAuthRepository: CloudAuthRepository,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : UserProfileRepository {

    @Inject
    constructor(
        supabaseProfileApi: SupabaseProfileApi,
        cloudAuthRepository: CloudAuthRepository
    ) : this(supabaseProfileApi, cloudAuthRepository, Dispatchers.IO)

    override suspend fun getProfile(userId: String): Result<UserProfile?> =
        withContext(ioDispatcher) {
            try {
                val token = cloudAuthRepository.getAccessToken(forceRefresh = false).getOrThrow()
                val response = supabaseProfileApi.getProfile(
                    authHeader = "Bearer $token",
                    idFilter = "eq.$userId"
                )

                if (response.isSuccessful) {
                    val list = response.body().orEmpty()
                    if (list.isEmpty()) {
                        // In PostgREST, an empty 200 OK array represents a missing profile (NotFound)
                        Result.success(null)
                    } else {
                        Result.success(list.first().toDomain())
                    }
                } else if (response.code() == 401) {
                    // Bounded retry with forced token refresh
                    val freshToken = cloudAuthRepository.getAccessToken(forceRefresh = true).getOrThrow()
                    val retryResponse = supabaseProfileApi.getProfile(
                        authHeader = "Bearer $freshToken",
                        idFilter = "eq.$userId"
                    )
                    if (retryResponse.isSuccessful) {
                        val list = retryResponse.body().orEmpty()
                        if (list.isEmpty()) {
                            Result.success(null)
                        } else {
                            Result.success(list.first().toDomain())
                        }
                    } else {
                        Result.failure(mapHttpError(retryResponse.code(), retryResponse.errorBody()?.string()))
                    }
                } else {
                    Result.failure(mapHttpError(response.code(), response.errorBody()?.string()))
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                Result.failure(t)
            }
        }

    override suspend fun syncProfile(profile: UserProfile): Result<UserProfile> =
        withContext(ioDispatcher) {
            try {
                val token = cloudAuthRepository.getAccessToken(forceRefresh = false).getOrThrow()
                val response = supabaseProfileApi.upsertProfile(
                    authHeader = "Bearer $token",
                    profile = SupabaseProfileDto.fromDomain(profile)
                )

                if (response.isSuccessful) {
                    val resultDto = response.body()?.firstOrNull()
                        ?: throw IllegalStateException("Empty response body from Supabase PostgREST")
                    Result.success(resultDto.toDomain())
                } else if (response.code() == 401) {
                    // Bounded retry with forced token refresh
                    val freshToken = cloudAuthRepository.getAccessToken(forceRefresh = true).getOrThrow()
                    val retryResponse = supabaseProfileApi.upsertProfile(
                        authHeader = "Bearer $freshToken",
                        profile = SupabaseProfileDto.fromDomain(profile)
                    )
                    if (retryResponse.isSuccessful) {
                        val resultDto = retryResponse.body()?.firstOrNull()
                            ?: throw IllegalStateException("Empty response body after token refresh")
                        Result.success(resultDto.toDomain())
                    } else {
                        Result.failure(mapHttpError(retryResponse.code(), retryResponse.errorBody()?.string()))
                    }
                } else {
                    Result.failure(mapHttpError(response.code(), response.errorBody()?.string()))
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                Result.failure(t)
            }
        }

    private fun mapHttpError(code: Int, errorBody: String?): Throwable {
        val message = errorBody?.takeIf { it.isNotBlank() } ?: "HTTP $code error from Supabase"
        return when (code) {
            401 -> Exception("Unauthorized request to Supabase (401): $message")
            403 -> Exception("Forbidden: RLS violation or insufficient permissions (403): $message")
            404 -> Exception("Not found (404): $message")
            in 500..599 -> Exception("Supabase server error ($code): $message")
            else -> Exception("HTTP error $code: $message")
        }
    }
}
