package com.vibedevs3.netnest.data.auth.repository

import com.vibedevs3.netnest.data.auth.BuildConfig
import com.vibedevs3.netnest.data.auth.remote.SupabaseStorageApi
import com.vibedevs3.netnest.domain.auth.repository.CloudAuthRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import retrofit2.Response

class AvatarStorageRepositoryImplTest {

    private lateinit var supabaseStorageApi: SupabaseStorageApi
    private lateinit var cloudAuthRepository: CloudAuthRepository
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repository: AvatarStorageRepositoryImpl

    @BeforeEach
    fun setUp() {
        supabaseStorageApi = mockk()
        cloudAuthRepository = mockk()
        repository = AvatarStorageRepositoryImpl(
            supabaseStorageApi = supabaseStorageApi,
            cloudAuthRepository = cloudAuthRepository,
            ioDispatcher = testDispatcher
        )
    }

    @Test
    fun `uploadAvatar succeeds and returns public avatar URL`() = runTest(testDispatcher) {
        val userId = "firebase-user-123"
        val imageBytes = byteArrayOf(1, 2, 3, 4)
        val token = "valid-token"

        coEvery { cloudAuthRepository.getAccessToken(forceRefresh = false) } returns Result.success(token)
        coEvery {
            supabaseStorageApi.uploadObject(
                authHeader = "Bearer $token",
                upsert = "true",
                bucket = "avatars",
                path = "$userId/avatar.webp",
                body = any()
            )
        } returns Response.success("{}".toResponseBody("application/json".toMediaType()))

        val result = repository.uploadAvatar(userId, imageBytes)

        assertTrue(result.isSuccess)
        val expectedBaseUrl = if (BuildConfig.SUPABASE_URL.endsWith("/")) BuildConfig.SUPABASE_URL else "${BuildConfig.SUPABASE_URL}/"
        val expectedUrl = "${expectedBaseUrl}storage/v1/object/public/avatars/$userId/avatar.webp"
        assertEquals(expectedUrl, result.getOrThrow())
    }

    @Test
    fun `uploadAvatar refreshes token and retries once on 401 unauthorized`() = runTest(testDispatcher) {
        val userId = "firebase-user-123"
        val imageBytes = byteArrayOf(1, 2, 3)
        val expiredToken = "expired-token"
        val freshToken = "fresh-token"

        coEvery { cloudAuthRepository.getAccessToken(forceRefresh = false) } returns Result.success(expiredToken)
        coEvery { cloudAuthRepository.getAccessToken(forceRefresh = true) } returns Result.success(freshToken)

        coEvery {
            supabaseStorageApi.uploadObject(
                authHeader = "Bearer $expiredToken",
                upsert = "true",
                bucket = "avatars",
                path = "$userId/avatar.webp",
                body = any()
            )
        } returns Response.error(401, "{\"message\":\"JWT expired\"}".toResponseBody("application/json".toMediaType()))

        coEvery {
            supabaseStorageApi.uploadObject(
                authHeader = "Bearer $freshToken",
                upsert = "true",
                bucket = "avatars",
                path = "$userId/avatar.webp",
                body = any()
            )
        } returns Response.success("{}".toResponseBody("application/json".toMediaType()))

        val result = repository.uploadAvatar(userId, imageBytes)

        assertTrue(result.isSuccess)
        coVerify(exactly = 1) { cloudAuthRepository.getAccessToken(forceRefresh = true) }
    }

    @Test
    fun `uploadAvatar fails when 401 retry fails`() = runTest(testDispatcher) {
        val userId = "firebase-user-123"
        val imageBytes = byteArrayOf(1, 2, 3)

        coEvery { cloudAuthRepository.getAccessToken(forceRefresh = false) } returns Result.success("tok1")
        coEvery { cloudAuthRepository.getAccessToken(forceRefresh = true) } returns Result.success("tok2")

        coEvery {
            supabaseStorageApi.uploadObject(
                authHeader = any(),
                upsert = "true",
                bucket = "avatars",
                path = "$userId/avatar.webp",
                body = any()
            )
        } returns Response.error(401, "Unauthorized".toResponseBody("application/json".toMediaType()))

        val result = repository.uploadAvatar(userId, imageBytes)

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message?.contains("401") == true)
    }

    @Test
    fun `uploadAvatar fails on HTTP 403 Forbidden`() = runTest(testDispatcher) {
        val userId = "firebase-user-123"
        val imageBytes = byteArrayOf(1, 2, 3)

        coEvery { cloudAuthRepository.getAccessToken(forceRefresh = false) } returns Result.success("tok1")
        coEvery {
            supabaseStorageApi.uploadObject(
                authHeader = "Bearer tok1",
                upsert = "true",
                bucket = "avatars",
                path = "$userId/avatar.webp",
                body = any()
            )
        } returns Response.error(403, "RLS violation".toResponseBody("application/json".toMediaType()))

        val result = repository.uploadAvatar(userId, imageBytes)

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message?.contains("403") == true)
    }
}
