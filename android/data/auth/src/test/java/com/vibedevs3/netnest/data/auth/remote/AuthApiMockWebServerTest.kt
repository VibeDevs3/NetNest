package com.vibedevs3.netnest.data.auth.remote

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class AuthApiMockWebServerTest {

    private lateinit var mockWebServer: MockWebServer
    private lateinit var authApi: AuthApi

    @BeforeEach
    fun setUp() {
        mockWebServer = MockWebServer()
        mockWebServer.start()

        val json = Json { ignoreUnknownKeys = true }
        val contentType = "application/json".toMediaType()

        val retrofit = Retrofit.Builder()
            .baseUrl(mockWebServer.url("/"))
            .client(OkHttpClient.Builder().build())
            .addConverterFactory(json.asConverterFactory(contentType))
            .build()

        authApi = retrofit.create(AuthApi::class.java)
    }

    @AfterEach
    fun tearDown() {
        mockWebServer.shutdown()
    }

    @Test
    fun `setup sends POST to auth setup with JSON body and parses 200 response`() = runTest {
        val responseJson = """
            {
                "id": 1,
                "username": "admin"
            }
        """.trimIndent()

        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody(responseJson)
        )

        val response = authApi.setup(AdminCreateRequest(username = "admin", password = "password123"))

        assertEquals(1, response.id)
        assertEquals("admin", response.username)

        val recordedRequest = mockWebServer.takeRequest()
        assertEquals("POST", recordedRequest.method)
        assertEquals("/auth/setup", recordedRequest.path)
        val bodyString = recordedRequest.body.readUtf8()
        assertTrue(bodyString.contains("\"username\":\"admin\""))
        assertTrue(bodyString.contains("\"password\":\"password123\""))
    }

    @Test
    fun `login sends POST to auth login with x-www-form-urlencoded and parses 200 response`() = runTest {
        val responseJson = """
            {
                "access_token": "mocked_jwt_token_12345",
                "token_type": "bearer"
            }
        """.trimIndent()

        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody(responseJson)
        )

        val response = authApi.login(username = "admin", password = "secretpassword")

        assertEquals("mocked_jwt_token_12345", response.accessToken)
        assertEquals("bearer", response.tokenType)

        val recordedRequest = mockWebServer.takeRequest()
        assertEquals("POST", recordedRequest.method)
        assertEquals("/auth/login", recordedRequest.path)
        assertTrue(recordedRequest.getHeader("Content-Type")?.contains("application/x-www-form-urlencoded") == true)
        val bodyString = recordedRequest.body.readUtf8()
        assertTrue(bodyString.contains("username=admin"))
        assertTrue(bodyString.contains("password=secretpassword"))
    }

    @Test
    fun `login throws HttpException on 400 with detail`() = runTest {
        val errorJson = """
            {
                "detail": "Incorrect username or password"
            }
        """.trimIndent()

        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(400)
                .setHeader("Content-Type", "application/json")
                .setBody(errorJson)
        )

        val exception = assertThrows<HttpException> {
            authApi.login("admin", "wrongpassword")
        }

        assertEquals(400, exception.code())
    }

    @Test
    fun `getMe sends GET to auth me and parses AdminResponseDto`() = runTest {
        val responseJson = """
            {
                "id": 42,
                "username": "netnest_admin"
            }
        """.trimIndent()

        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody(responseJson)
        )

        val response = authApi.getMe()

        assertEquals(42, response.id)
        assertEquals("netnest_admin", response.username)

        val recordedRequest = mockWebServer.takeRequest()
        assertEquals("GET", recordedRequest.method)
        assertEquals("/auth/me", recordedRequest.path)
    }

    @Test
    fun `getMe throws HttpException 401 when unauthorized`() = runTest {
        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(401)
                .setHeader("Content-Type", "application/json")
                .setBody("""{"detail":"Could not validate credentials"}""")
        )

        val exception = assertThrows<HttpException> {
            authApi.getMe()
        }

        assertEquals(401, exception.code())
    }
}
