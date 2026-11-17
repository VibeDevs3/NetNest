package com.vibedevs3.netnest.core.network.interceptor

import com.vibedevs3.netnest.core.network.BoxHostProvider
import io.mockk.every
import io.mockk.mockk
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class DynamicHostInterceptorTest {

    private lateinit var mockWebServer: MockWebServer
    private lateinit var boxHostProvider: BoxHostProvider
    private lateinit var okHttpClient: OkHttpClient

    @Before
    fun setUp() {
        mockWebServer = MockWebServer()
        mockWebServer.start()

        boxHostProvider = mockk()
        // The interceptor checks the in-memory pairing URL first; default it to
        // null so individual tests can drive the persistent base URL below.
        every { boxHostProvider.getCandidateBaseUrl() } returns null

        val dynamicHostInterceptor = DynamicHostInterceptor(boxHostProvider)
        okHttpClient = OkHttpClient.Builder()
            .addInterceptor(dynamicHostInterceptor)
            .build()
    }

    @After
    fun tearDown() {
        mockWebServer.shutdown()
    }

    @Test
    fun `intercept redirects request scheme host and port to configured Box URL`() {
        // Point base URL to our MockWebServer
        val targetBaseUrl = mockWebServer.url("/api/v1/").toString()
        every { boxHostProvider.getBaseUrl() } returns targetBaseUrl

        mockWebServer.enqueue(MockResponse().setResponseCode(200).setBody("{\"status\":\"ok\"}"))

        // Original request dispatched to placeholder host
        val originalRequest = Request.Builder()
            .url("http://127.0.0.1:8000/api/v1/devices?filter=active")
            .header("X-Custom", "test-header")
            .build()

        val response = okHttpClient.newCall(originalRequest).execute()
        assertEquals(200, response.code)

        val recordedRequest = mockWebServer.takeRequest()
        assertEquals("/api/v1/devices?filter=active", recordedRequest.path)
        assertEquals("test-header", recordedRequest.getHeader("X-Custom"))
    }

    @Test
    fun `intercept proceeds untouched when configured URL is null`() {
        every { boxHostProvider.getBaseUrl() } returns null

        mockWebServer.enqueue(MockResponse().setResponseCode(200))

        val request = Request.Builder()
            .url(mockWebServer.url("/health"))
            .build()

        val response = okHttpClient.newCall(request).execute()
        assertEquals(200, response.code)
    }

    @Test
    fun `intercept proceeds untouched when configured URL is blank`() {
        every { boxHostProvider.getBaseUrl() } returns "   "

        mockWebServer.enqueue(MockResponse().setResponseCode(200))

        val request = Request.Builder()
            .url(mockWebServer.url("/health"))
            .build()

        val response = okHttpClient.newCall(request).execute()
        assertEquals(200, response.code)
    }

    @Test
    fun `intercept proceeds untouched when configured URL is malformed`() {
        every { boxHostProvider.getBaseUrl() } returns "not-a-valid-url"

        mockWebServer.enqueue(MockResponse().setResponseCode(200))

        val request = Request.Builder()
            .url(mockWebServer.url("/health"))
            .build()

        val response = okHttpClient.newCall(request).execute()
        assertEquals(200, response.code)
    }
}
