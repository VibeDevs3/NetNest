package com.vibedevs3.netnest.data.auth.remote

import com.vibedevs3.netnest.data.auth.BuildConfig
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class SupabaseApiKeyInterceptorTest {

    private lateinit var mockWebServer: MockWebServer
    private lateinit var okHttpClient: OkHttpClient

    @BeforeEach
    fun setUp() {
        mockWebServer = MockWebServer()
        mockWebServer.start()

        okHttpClient = OkHttpClient.Builder()
            .addInterceptor(SupabaseApiKeyInterceptor())
            .build()
    }

    @AfterEach
    fun tearDown() {
        mockWebServer.shutdown()
    }

    @Test
    fun `interceptor injects apikey, Content-Type, and Accept headers into request`() {
        mockWebServer.enqueue(MockResponse().setResponseCode(200).setBody("[]"))

        val request = Request.Builder()
            .url(mockWebServer.url("/rest/v1/profiles"))
            .build()

        val response = okHttpClient.newCall(request).execute()
        response.close()

        val recordedRequest = mockWebServer.takeRequest()
        assertEquals(BuildConfig.SUPABASE_ANON_KEY, recordedRequest.getHeader("apikey"))
        assertEquals("application/json", recordedRequest.getHeader("Content-Type"))
        assertEquals("application/json", recordedRequest.getHeader("Accept"))
    }

    @Test
    fun `interceptor preserves custom Content-Type for binary requests`() {
        mockWebServer.enqueue(MockResponse().setResponseCode(200).setBody("{}"))

        val mediaType = "image/webp".toMediaType()
        val request = Request.Builder()
            .url(mockWebServer.url("/storage/v1/object/avatars/user123/avatar.webp"))
            .post(byteArrayOf(1, 2, 3).toRequestBody(mediaType))
            .build()

        val response = okHttpClient.newCall(request).execute()
        response.close()

        val recordedRequest = mockWebServer.takeRequest()
        assertEquals(BuildConfig.SUPABASE_ANON_KEY, recordedRequest.getHeader("apikey"))
        assertEquals("image/webp", recordedRequest.getHeader("Content-Type"))
    }
}
