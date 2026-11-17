package com.vibedevs3.netnest.data.health.repository

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.util.concurrent.TimeUnit

class HealthRepositoryImplTest {

    private lateinit var mockWebServer: MockWebServer
    private lateinit var json: Json
    private lateinit var repository: HealthRepositoryImpl

    @BeforeEach
    fun setUp() {
        mockWebServer = MockWebServer()
        mockWebServer.start()

        json = Json {
            ignoreUnknownKeys = true
            isLenient = true
        }

        val testClient = OkHttpClient.Builder()
            .connectTimeout(2, TimeUnit.SECONDS)
            .readTimeout(2, TimeUnit.SECONDS)
            .build()

        repository = HealthRepositoryImpl(json, testClient)
    }

    @AfterEach
    fun tearDown() {
        mockWebServer.shutdown()
    }

    @Test
    fun `probeHealth returns success when server responds 200 with valid health schema`() = runTest {
        val jsonBody = """
            {
              "status": "healthy",
              "timestamp": "2026-03-29T10:00:00Z",
              "services": {
                "api": "up",
                "database": "up",
                "dns_engine": "up",
                "activity_sync": "up"
              }
            }
        """.trimIndent()

        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody(jsonBody)
        )

        // MockWebServer URL on localhost loopback
        val serverBaseUrl = mockWebServer.url("/api/v1/").toString()

        val result = repository.probeHealth(serverBaseUrl)

        assertTrue(result.isSuccess)
        val health = result.getOrNull()!!
        assertEquals("healthy", health.status)
        assertEquals("up", health.api)
        assertEquals("up", health.database)
        assertEquals("up", health.dnsEngine)
        assertEquals("up", health.activitySync)
        assertTrue(health.isHealthy)

        val recordedRequest = mockWebServer.takeRequest(1, TimeUnit.SECONDS)
        assertEquals("/api/v1/health", recordedRequest?.path)
        assertEquals("GET", recordedRequest?.method)
    }

    @Test
    fun `probeHealth returns failure when server responds 500 error`() = runTest {
        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(500)
                .setBody("""{"error": "Internal server error"}""")
        )

        val serverBaseUrl = mockWebServer.url("/api/v1/").toString()
        val result = repository.probeHealth(serverBaseUrl)

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message?.contains("500") == true)
    }

    @Test
    fun `probeHealth rejects invalid candidate url without network call`() = runTest {
        val result = repository.probeHealth("not-a-valid-ip-or-host:99999")

        assertTrue(result.isFailure)
        assertEquals(0, mockWebServer.requestCount)
    }

    @Test
    fun `probeHealth rejects public domain name via BoxUrlValidator`() = runTest {
        val result = repository.probeHealth("https://api.google.com")

        assertTrue(result.isFailure)
        assertEquals(0, mockWebServer.requestCount)
    }

    @Test
    fun `getFilteringStatus returns success when SystemApi responds`() = runTest {
        val fakeSystemApi = FakeSystemApi()
        val repoWithApi = HealthRepositoryImpl(json, null, dagger.Lazy { fakeSystemApi })

        val result = repoWithApi.getFilteringStatus()
        assertTrue(result.isSuccess)
        assertEquals(true, result.getOrNull())
    }

    @Test
    fun `setFilteringStatus returns updated status when SystemApi responds`() = runTest {
        val fakeSystemApi = FakeSystemApi()
        val repoWithApi = HealthRepositoryImpl(json, null, dagger.Lazy { fakeSystemApi })

        val result = repoWithApi.setFilteringStatus(false)
        assertTrue(result.isSuccess)
        assertEquals(false, result.getOrNull())
    }

    @Test
    fun `pauseFiltering sends duration and returns server pause window`() = runTest {
        val fakeSystemApi = FakeSystemApi()
        val repoWithApi = HealthRepositoryImpl(json, null, dagger.Lazy { fakeSystemApi })

        val result = repoWithApi.pauseFiltering(30)

        assertTrue(result.isSuccess)
        val state = result.getOrNull()!!
        assertEquals(false, state.enabled)
        assertEquals("2026-10-27T11:30:00Z", state.pausedUntil)
        assertTrue(state.hasScheduledPause)
        assertEquals(30, fakeSystemApi.lastPauseMinutes)
    }

    @Test
    fun `resumeFiltering clears the pause`() = runTest {
        val fakeSystemApi = FakeSystemApi()
        val repoWithApi = HealthRepositoryImpl(json, null, dagger.Lazy { fakeSystemApi })

        val result = repoWithApi.resumeFiltering()

        assertTrue(result.isSuccess)
        val state = result.getOrNull()!!
        assertEquals(true, state.enabled)
        assertEquals(null, state.pausedUntil)
    }

    @Test
    fun `getSystemInfo maps diagnostics without zero-filling latency`() = runTest {
        val fakeSystemApi = FakeSystemApi()
        val repoWithApi = HealthRepositoryImpl(json, null, dagger.Lazy { fakeSystemApi })

        val result = repoWithApi.getSystemInfo()

        assertTrue(result.isSuccess)
        val info = result.getOrNull()!!
        assertEquals("NetNest One", info.boxName)
        assertEquals("NetNest One", info.boxModel)
        assertEquals("1.0.0", info.firmwareVersion)
        assertEquals(6, info.dnsLatencyMs)
        assertEquals("0.107.52", info.dnsEngineVersion)
    }

    @Test
    fun `pauseFiltering propagates transport failure`() = runTest {
        val fakeSystemApi = FakeSystemApi().apply { throwOnPause = true }
        val repoWithApi = HealthRepositoryImpl(json, null, dagger.Lazy { fakeSystemApi })

        val result = repoWithApi.pauseFiltering(15)

        assertTrue(result.isFailure)
        assertEquals("pause failed", result.exceptionOrNull()?.message)
    }

    private class FakeSystemApi : com.vibedevs3.netnest.data.health.remote.SystemApi {
        var lastPauseMinutes: Int? = null
        var throwOnPause = false

        override suspend fun getFilteringStatus(): com.vibedevs3.netnest.data.health.remote.FilteringStatusDto =
            com.vibedevs3.netnest.data.health.remote.FilteringStatusDto(
                filteringEnabled = true,
                pausedUntil = null
            )

        override suspend fun setFilteringStatus(
            request: com.vibedevs3.netnest.data.health.remote.FilteringUpdateDto
        ): com.vibedevs3.netnest.data.health.remote.FilteringStatusDto =
            com.vibedevs3.netnest.data.health.remote.FilteringStatusDto(
                filteringEnabled = request.enabled
            )

        override suspend fun pauseFiltering(
            request: com.vibedevs3.netnest.data.health.remote.FilteringPauseRequestDto
        ): com.vibedevs3.netnest.data.health.remote.FilteringStatusDto {
            if (throwOnPause) throw java.io.IOException("pause failed")
            lastPauseMinutes = request.durationMinutes
            return com.vibedevs3.netnest.data.health.remote.FilteringStatusDto(
                filteringEnabled = false,
                pausedUntil = "2026-10-27T11:30:00Z"
            )
        }

        override suspend fun resumeFiltering(): com.vibedevs3.netnest.data.health.remote.FilteringStatusDto =
            com.vibedevs3.netnest.data.health.remote.FilteringStatusDto(
                filteringEnabled = true,
                pausedUntil = null
            )

        override suspend fun getSystemInfo(): com.vibedevs3.netnest.data.health.remote.SystemInfoDto =
            com.vibedevs3.netnest.data.health.remote.SystemInfoDto(
                boxName = "NetNest One",
                lanIp = "192.168.0.10",
                dnsPort = 53,
                dnsEngineVersion = "0.107.52",
                dnsLatencyMs = 6,
                filteringEnabled = true,
                filteringPausedUntil = null,
                lastActivitySyncAt = "2026-10-27T10:00:00Z"
            )

        var factoryResetCalled = false
        override suspend fun factoryReset(): com.vibedevs3.netnest.data.health.remote.FactoryResetResponseDto {
            factoryResetCalled = true
            return com.vibedevs3.netnest.data.health.remote.FactoryResetResponseDto(success = true)
        }

        override suspend fun scanWifi(): retrofit2.Response<okhttp3.ResponseBody> {
            val body = okhttp3.ResponseBody.create(null, "[]")
            return retrofit2.Response.success(body)
        }

        override suspend fun configureWifi(
            request: com.vibedevs3.netnest.data.health.remote.WifiConfigRequestDto
        ): com.vibedevs3.netnest.data.health.remote.WifiConfigResponseDto {
            return com.vibedevs3.netnest.data.health.remote.WifiConfigResponseDto(status = "ok", message = "configured")
        }
    }

    @Test
    fun `factoryReset delegates to SystemApi and returns success`() = runTest {
        val fakeApi = FakeSystemApi()
        val repo = HealthRepositoryImpl(
            json = json,
            systemApiLazy = { fakeApi }
        )
        val result = repo.factoryReset()
        assertTrue(result.isSuccess)
        assertTrue(fakeApi.factoryResetCalled)
    }
}
