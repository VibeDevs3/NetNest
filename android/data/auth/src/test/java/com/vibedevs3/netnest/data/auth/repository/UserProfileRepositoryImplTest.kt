package com.vibedevs3.netnest.data.auth.repository

import com.vibedevs3.netnest.data.auth.model.SupabaseProfileDto
import com.vibedevs3.netnest.data.auth.remote.SupabaseProfileApi
import com.vibedevs3.netnest.domain.auth.model.UserProfile
import com.vibedevs3.netnest.domain.auth.repository.CloudAuthRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class UserProfileRepositoryImplTest {

    private lateinit var mockWebServer: MockWebServer
    private lateinit var cloudAuthRepository: CloudAuthRepository
    private lateinit var supabaseProfileApi: SupabaseProfileApi
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repository: UserProfileRepositoryImpl

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    @BeforeEach
    fun setUp() {
        mockWebServer = MockWebServer()
        mockWebServer.start()

        val contentType = "application/json".toMediaType()
        val retrofit = Retrofit.Builder()
            .baseUrl(mockWebServer.url("/"))
            .client(OkHttpClient())
            .addConverterFactory(json.asConverterFactory(contentType))
            .build()

        supabaseProfileApi = retrofit.create(SupabaseProfileApi::class.java)
        cloudAuthRepository = mockk()

        repository = UserProfileRepositoryImpl(
            supabaseProfileApi = supabaseProfileApi,
            cloudAuthRepository = cloudAuthRepository,
            ioDispatcher = testDispatcher
        )
    }

    @AfterEach
    fun tearDown() {
        mockWebServer.shutdown()
    }

    @Test
    fun `getProfile returns UserProfile when profile exists`() = runTest(testDispatcher) {
        val jsonBody = """
            [
              {
                "id": "user-123",
                "email": "parent@example.com",
                "display_name": "Parent Name",
                "avatar_url": "https://example.com/avatar.jpg",
                "provider": "google",
                "role": "father",
                "created_at": "2026-10-13T12:00:00Z",
                "updated_at": "2026-10-13T12:00:00Z"
              }
            ]
        """.trimIndent()
        mockWebServer.enqueue(MockResponse().setResponseCode(200).setBody(jsonBody))
        coEvery { cloudAuthRepository.getAccessToken(forceRefresh = false) } returns Result.success("valid.jwt.token")

        val result = repository.getProfile("user-123")

        assertTrue(result.isSuccess)
        val profile = result.getOrNull()
        assertEquals("user-123", profile?.id)
        assertEquals("parent@example.com", profile?.email)
        assertEquals("Parent Name", profile?.displayName)
        assertEquals("https://example.com/avatar.jpg", profile?.avatarUrl)
        assertEquals("google", profile?.provider)
        assertEquals("father", profile?.role)
        assertEquals(com.vibedevs3.netnest.domain.auth.model.FamilyRole.FATHER, profile?.familyRole)
        assertEquals("2026-10-13T12:00:00Z", profile?.createdAt)

        val recorded = mockWebServer.takeRequest()
        assertEquals("Bearer valid.jwt.token", recorded.getHeader("Authorization"))
        assertTrue(recorded.path?.contains("id=eq.user-123") == true)
        assertTrue(recorded.path?.contains("role") == true)
    }

    @Test
    fun `getProfile returns null on empty 200 OK array (NotFound semantics)`() = runTest(testDispatcher) {
        mockWebServer.enqueue(MockResponse().setResponseCode(200).setBody("[]"))
        coEvery { cloudAuthRepository.getAccessToken(forceRefresh = false) } returns Result.success("valid.jwt.token")

        val result = repository.getProfile("missing-user")

        assertTrue(result.isSuccess)
        assertNull(result.getOrNull())
    }

    @Test
    fun `getProfile refreshes token on 401 and succeeds on second attempt`() = runTest(testDispatcher) {
        mockWebServer.enqueue(MockResponse().setResponseCode(401).setBody("""{"message":"Invalid JWT"}"""))
        mockWebServer.enqueue(MockResponse().setResponseCode(200).setBody("""
            [
              {
                "id": "retry-user",
                "email": "retry@example.com",
                "display_name": "Retry User",
                "avatar_url": null,
                "provider": "password"
              }
            ]
        """.trimIndent()))

        coEvery { cloudAuthRepository.getAccessToken(forceRefresh = false) } returns Result.success("stale.token")
        coEvery { cloudAuthRepository.getAccessToken(forceRefresh = true) } returns Result.success("fresh.token")

        val result = repository.getProfile("retry-user")

        assertTrue(result.isSuccess)
        assertEquals("retry-user", result.getOrNull()?.id)
        coVerify(exactly = 1) { cloudAuthRepository.getAccessToken(forceRefresh = false) }
        coVerify(exactly = 1) { cloudAuthRepository.getAccessToken(forceRefresh = true) }

        val req1 = mockWebServer.takeRequest()
        val req2 = mockWebServer.takeRequest()
        assertEquals("Bearer stale.token", req1.getHeader("Authorization"))
        assertEquals("Bearer fresh.token", req2.getHeader("Authorization"))
    }

    @Test
    fun `getProfile fails when second attempt after 401 still returns 401`() = runTest(testDispatcher) {
        mockWebServer.enqueue(MockResponse().setResponseCode(401).setBody("""{"message":"Expired"}"""))
        mockWebServer.enqueue(MockResponse().setResponseCode(401).setBody("""{"message":"Still Expired"}"""))

        coEvery { cloudAuthRepository.getAccessToken(forceRefresh = false) } returns Result.success("stale.token")
        coEvery { cloudAuthRepository.getAccessToken(forceRefresh = true) } returns Result.success("fresh.token")

        val result = repository.getProfile("fail-user")

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message?.contains("401") == true)
    }

    @Test
    fun `syncProfile performs upsert and returns mapped UserProfile`() = runTest(testDispatcher) {
        val responseJson = """
            [
              {
                "id": "upsert-uid",
                "email": "upsert@example.com",
                "display_name": "Upserted Name",
                "avatar_url": "https://photo.url",
                "provider": "google",
                "created_at": "2026-10-13T10:00:00Z",
                "updated_at": "2026-10-13T12:00:00Z"
              }
            ]
        """.trimIndent()
        mockWebServer.enqueue(MockResponse().setResponseCode(201).setBody(responseJson))
        coEvery { cloudAuthRepository.getAccessToken(forceRefresh = false) } returns Result.success("auth.token")

        val input = UserProfile(
            id = "upsert-uid",
            email = "upsert@example.com",
            displayName = "Upserted Name",
            avatarUrl = "https://photo.url",
            provider = "google"
        )
        val result = repository.syncProfile(input)

        assertTrue(result.isSuccess)
        val saved = result.getOrNull()
        assertEquals("upsert-uid", saved?.id)
        assertEquals("Upserted Name", saved?.displayName)

        val recorded = mockWebServer.takeRequest()
        assertEquals("Bearer auth.token", recorded.getHeader("Authorization"))
        assertEquals("resolution=merge-duplicates,return=representation", recorded.getHeader("Prefer"))
        assertTrue(recorded.path?.contains("on_conflict=id") == true)
        assertTrue(recorded.path?.contains("role") == true)
    }

    @Test
    fun `syncProfile refreshes token on 401 and succeeds on second attempt`() = runTest(testDispatcher) {
        mockWebServer.enqueue(MockResponse().setResponseCode(401).setBody("""{"message":"Unauthorized"}"""))
        mockWebServer.enqueue(MockResponse().setResponseCode(200).setBody("""
            [
              {
                "id": "user-retry-sync",
                "email": "sync@example.com",
                "display_name": "Sync",
                "avatar_url": null,
                "provider": "password"
              }
            ]
        """.trimIndent()))

        coEvery { cloudAuthRepository.getAccessToken(forceRefresh = false) } returns Result.success("stale.token")
        coEvery { cloudAuthRepository.getAccessToken(forceRefresh = true) } returns Result.success("fresh.token")

        val profile = UserProfile("user-retry-sync", "sync@example.com", "Sync", null)
        val result = repository.syncProfile(profile)

        assertTrue(result.isSuccess)
        assertEquals("user-retry-sync", result.getOrNull()?.id)
        coVerify(exactly = 1) { cloudAuthRepository.getAccessToken(forceRefresh = true) }
    }

    @Test
    fun `syncProfile maps HTTP 403 Forbidden to RLS violation error`() = runTest(testDispatcher) {
        mockWebServer.enqueue(MockResponse().setResponseCode(403).setBody("""{"message":"new row violates row-level security policy"}"""))
        coEvery { cloudAuthRepository.getAccessToken(forceRefresh = false) } returns Result.success("auth.token")

        val profile = UserProfile("forbidden-uid", "forbidden@example.com", "Forbidden", null)
        val result = repository.syncProfile(profile)

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message?.contains("Forbidden") == true)
    }

    @Test
    fun `syncProfile maps HTTP 500 server error to server error exception`() = runTest(testDispatcher) {
        mockWebServer.enqueue(MockResponse().setResponseCode(500).setBody("""Internal server error"""))
        coEvery { cloudAuthRepository.getAccessToken(forceRefresh = false) } returns Result.success("auth.token")

        val profile = UserProfile("err-uid", "err@example.com", "Err", null)
        val result = repository.syncProfile(profile)

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message?.contains("500") == true)
    }
}
