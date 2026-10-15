package com.vibedevs3.netnest.data.auth.repository

import com.vibedevs3.netnest.data.auth.BuildConfig
import com.vibedevs3.netnest.data.auth.remote.SupabaseStorageApi
import com.vibedevs3.netnest.domain.auth.repository.AvatarStorageRepository
import com.vibedevs3.netnest.domain.auth.repository.CloudAuthRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Production implementation of [AvatarStorageRepository] uploading user avatars to Supabase Storage.
 * Enforces token injection, bounded single 401 token refresh retry, and authenticated URL resolution.
 */
@Singleton
class AvatarStorageRepositoryImpl(
    private val supabaseStorageApi: SupabaseStorageApi,
    private val cloudAuthRepository: CloudAuthRepository,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : AvatarStorageRepository {

    @Inject
    constructor(
        supabaseStorageApi: SupabaseStorageApi,
        cloudAuthRepository: CloudAuthRepository
    ) : this(supabaseStorageApi, cloudAuthRepository, Dispatchers.IO)

    override suspend fun uploadAvatar(userId: String, imageBytes: ByteArray): Result<String> =
        withContext(ioDispatcher) {
            try {
                val token = cloudAuthRepository.getAccessToken(forceRefresh = false).getOrThrow()
                val requestBody = imageBytes.toRequestBody("image/webp".toMediaType())
                val path = "$userId/avatar.webp"

                val response = supabaseStorageApi.uploadObject(
                    authHeader = "Bearer $token",
                    upsert = "true",
                    bucket = BUCKET_NAME,
                    path = path,
                    body = requestBody
                )

                if (response.isSuccessful) {
                    Result.success(buildPublicUrl(userId))
                } else if (response.code() == 401) {
                    // Bounded single retry with forced token refresh
                    val freshToken = cloudAuthRepository.getAccessToken(forceRefresh = true).getOrThrow()
                    val retryResponse = supabaseStorageApi.uploadObject(
                        authHeader = "Bearer $freshToken",
                        upsert = "true",
                        bucket = BUCKET_NAME,
                        path = path,
                        body = imageBytes.toRequestBody("image/webp".toMediaType())
                    )
                    if (retryResponse.isSuccessful) {
                        Result.success(buildPublicUrl(userId))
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

    private fun buildPublicUrl(userId: String): String {
        val baseUrl = if (BuildConfig.SUPABASE_URL.endsWith("/")) BuildConfig.SUPABASE_URL else "${BuildConfig.SUPABASE_URL}/"
        return "${baseUrl}storage/v1/object/public/$BUCKET_NAME/$userId/avatar.webp"
    }

    private fun mapHttpError(code: Int, errorBody: String?): Throwable {
        val message = errorBody?.takeIf { it.isNotBlank() } ?: "HTTP $code error from Supabase Storage"
        return when (code) {
            401 -> Exception("Unauthorized request to Supabase Storage (401): $message")
            403 -> Exception("Forbidden: RLS violation or insufficient permissions (403): $message")
            404 -> Exception("Not found (404): $message")
            in 500..599 -> Exception("Supabase server error ($code): $message")
            else -> Exception("HTTP error $code: $message")
        }
    }

    companion object {
        const val BUCKET_NAME = "avatars"
    }
}
