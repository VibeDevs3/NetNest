package com.vibedevs3.netnest.core.network.interceptor

import com.vibedevs3.netnest.core.network.BoxHostProvider
import com.vibedevs3.netnest.core.security.storage.TokenDataStore
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class AuthInterceptorTest {

    private lateinit var mockWebServer: MockWebServer
    private lateinit var tokenDataStore: TokenDataStore
    private lateinit var boxHostProvider: BoxHostProvider
    private lateinit var boxSessionNotifier: com.vibedevs3.netnest.core.network.BoxSessionNotifier
    private lateinit var okHttpClient: OkHttpClient

    @Before
    fun setUp() {
        mockWebServer = MockWebServer()
        mockWebServer.start()

        tokenDataStore = mockk(relaxed = true)
        boxHostProvider = mockk()
        boxSessionNotifier = mockk(relaxed = true)

        // By default, configure BoxHostProvider to point to MockWebServer
        every { boxHostProvider.getBaseUrl() } returns mockWebServer.url("/api/v1/").toString()

        val authInterceptor = AuthInterceptor(tokenDataStore, boxHostProvider, boxSessionNotifier)
        okHttpClient = OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .build()
    }

    @After
    fun tearDown() {
        mockWebServer.shutdown()
    }

    @Test
    fun `intercept adds Authorization header when token exists and host matches`() = runTest {
        val testToken = "test_jwt_token"
        coEvery { tokenDataStore.getToken() } returns testToken

        mockWebServer.enqueue(MockResponse().setResponseCode(200))

        val request = Request.Builder()
            .url(mockWebServer.url("/devices"))
            .build()

        okHttpClient.newCall(request).execute()

        val recordedRequest = mockWebServer.takeRequest()
        assertEquals("Bearer $testToken", recordedRequest.getHeader("Authorization"))
    }

    @Test
    fun `intercept does not add Authorization header when host does not match configured Box host`() = runTest {
        val testToken = "test_jwt_token"
        coEvery { tokenDataStore.getToken() } returns testToken

        // Configured host is set to a different address
        every { boxHostProvider.getBaseUrl() } returns "http://192.168.0.171:8000/api/v1/"

        mockWebServer.enqueue(MockResponse().setResponseCode(200))

        // Request dispatched to MockWebServer (whose host is localhost/127.0.0.1, not 192.168.0.171)
        val request = Request.Builder()
            .url(mockWebServer.url("/devices"))
            .build()

        okHttpClient.newCall(request).execute()

        val recordedRequest = mockWebServer.takeRequest()
        assertNull(recordedRequest.getHeader("Authorization"))
        coVerify(exactly = 0) { tokenDataStore.getToken() }
    }

    @Test
    fun `intercept does not add Authorization header when configured Box host is null`() = runTest {
        val testToken = "test_jwt_token"
        coEvery { tokenDataStore.getToken() } returns testToken
        every { boxHostProvider.getBaseUrl() } returns null

        mockWebServer.enqueue(MockResponse().setResponseCode(200))

        val request = Request.Builder()
            .url(mockWebServer.url("/devices"))
            .build()

        okHttpClient.newCall(request).execute()

        val recordedRequest = mockWebServer.takeRequest()
        assertNull(recordedRequest.getHeader("Authorization"))
        coVerify(exactly = 0) { tokenDataStore.getToken() }
    }

    @Test
    fun `intercept skips Authorization header for unauthenticated endpoints`() = runTest {
        coEvery { tokenDataStore.getToken() } returns "some_token"

        mockWebServer.enqueue(MockResponse().setResponseCode(200))

        val request = Request.Builder()
            .url(mockWebServer.url("/auth/login"))
            .build()

        okHttpClient.newCall(request).execute()

        val recordedRequest = mockWebServer.takeRequest()
        assertNull(recordedRequest.getHeader("Authorization"))
        coVerify(exactly = 0) { tokenDataStore.getToken() }
    }

    @Test
    fun `intercept proceeds without Authorization header when token is null`() = runTest {
        coEvery { tokenDataStore.getToken() } returns null

        mockWebServer.enqueue(MockResponse().setResponseCode(401))

        val request = Request.Builder()
            .url(mockWebServer.url("/devices"))
            .build()

        okHttpClient.newCall(request).execute()

        val recordedRequest = mockWebServer.takeRequest()
        assertNull(recordedRequest.getHeader("Authorization"))
    }

    @Test
    fun `intercept does not clear a newer token when a stale request returns 401`() = runTest {
        coEvery { tokenDataStore.getToken() } returnsMany listOf("stale_token", "fresh_token")

        mockWebServer.enqueue(MockResponse().setResponseCode(401))

        val request = Request.Builder()
            .url(mockWebServer.url("/devices"))
            .build()

        okHttpClient.newCall(request).execute()

        coVerify(exactly = 0) { tokenDataStore.clearToken() }
    }

    @Test
    fun `intercept clears token when 401 Unauthorized is returned`() = runTest {
        coEvery { tokenDataStore.getToken() } returns "invalid_token"

        mockWebServer.enqueue(MockResponse().setResponseCode(401))

        val request = Request.Builder()
            .url(mockWebServer.url("/devices"))
            .build()

        okHttpClient.newCall(request).execute()

        coVerify(exactly = 1) { tokenDataStore.clearToken() }
        io.mockk.verify(exactly = 1) { boxSessionNotifier.notifySessionExpired() }
    }

    @Test
    fun `intercept does not clear token on 200 OK`() = runTest {
        coEvery { tokenDataStore.getToken() } returns "valid_token"

        mockWebServer.enqueue(MockResponse().setResponseCode(200))

        val request = Request.Builder()
            .url(mockWebServer.url("/devices"))
            .build()

        okHttpClient.newCall(request).execute()

        coVerify(exactly = 0) { tokenDataStore.clearToken() }
    }

    @Test
    fun `intercept does not overwrite existing Authorization header`() = runTest {
        val testToken = "test_jwt_token"
        coEvery { tokenDataStore.getToken() } returns testToken

        mockWebServer.enqueue(MockResponse().setResponseCode(200))

        val request = Request.Builder()
            .url(mockWebServer.url("/devices"))
            .addHeader("Authorization", "Bearer existing_token")
            .build()

        okHttpClient.newCall(request).execute()

        val recordedRequest = mockWebServer.takeRequest()
        assertEquals("Bearer existing_token", recordedRequest.getHeader("Authorization"))
    }
}
