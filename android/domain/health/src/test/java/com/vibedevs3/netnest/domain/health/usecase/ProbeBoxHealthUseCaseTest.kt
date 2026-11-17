package com.vibedevs3.netnest.domain.health.usecase

import com.vibedevs3.netnest.domain.health.model.AvailableWifiNetwork
import com.vibedevs3.netnest.domain.health.model.BoxHealth
import com.vibedevs3.netnest.domain.health.model.BoxSystemInfo
import com.vibedevs3.netnest.domain.health.model.FilteringState
import com.vibedevs3.netnest.domain.health.repository.HealthRepository
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ProbeBoxHealthUseCaseTest {

    private val fakeHealth = BoxHealth(
        status = "ok",
        api = "healthy",
        database = "healthy",
        dnsEngine = "healthy",
        activitySync = "healthy"
    )

    @Test
    fun `invoke delegates probe to health repository and returns success`() = runTest {
        val fakeRepo = object : HealthRepository {
            override suspend fun probeHealth(candidateBaseUrl: String): Result<BoxHealth> {
                return Result.success(fakeHealth)
            }
            override suspend fun getFilteringStatus(): Result<Boolean> = Result.success(true)
            override suspend fun setFilteringStatus(enabled: Boolean): Result<Boolean> = Result.success(enabled)
            override suspend fun getFilteringState(): Result<FilteringState> =
                Result.success(FilteringState(enabled = true))
            override suspend fun pauseFiltering(durationMinutes: Int): Result<FilteringState> =
                Result.success(FilteringState(enabled = false, pausedUntil = "2026-10-27T11:30:00Z"))
            override suspend fun resumeFiltering(): Result<FilteringState> =
                Result.success(FilteringState(enabled = true))
            override suspend fun getSystemInfo(): Result<BoxSystemInfo> =
                Result.failure(UnsupportedOperationException("Not used in this test"))
            override suspend fun factoryReset(): Result<Unit> = Result.success(Unit)
            override suspend fun scanWifi(): Result<List<AvailableWifiNetwork>> =
                Result.success(emptyList())
            override suspend fun configureWifi(ssid: String, password: String): Result<Unit> =
                Result.success(Unit)
        }
        val useCase = ProbeBoxHealthUseCase(fakeRepo)
        val result = useCase("http://192.168.0.171:8000/api/v1/")

        assertTrue(result.isSuccess)
        assertEquals(fakeHealth, result.getOrNull())
        assertTrue(result.getOrNull()!!.isHealthy)
        assertTrue(result.getOrNull()!!.isDnsEngineActive)
    }

    @Test
    fun `invoke returns failure when repository fails`() = runTest {
        val fakeRepo = object : HealthRepository {
            override suspend fun probeHealth(candidateBaseUrl: String): Result<BoxHealth> {
                return Result.failure(java.net.ConnectException("Connection refused"))
            }
            override suspend fun getFilteringStatus(): Result<Boolean> = Result.failure(java.net.ConnectException("Connection refused"))
            override suspend fun setFilteringStatus(enabled: Boolean): Result<Boolean> = Result.failure(java.net.ConnectException("Connection refused"))
            override suspend fun getFilteringState(): Result<FilteringState> =
                Result.failure(java.net.ConnectException("Connection refused"))
            override suspend fun pauseFiltering(durationMinutes: Int): Result<FilteringState> =
                Result.failure(java.net.ConnectException("Connection refused"))
            override suspend fun resumeFiltering(): Result<FilteringState> =
                Result.failure(java.net.ConnectException("Connection refused"))
            override suspend fun getSystemInfo(): Result<BoxSystemInfo> =
                Result.failure(java.net.ConnectException("Connection refused"))
            override suspend fun factoryReset(): Result<Unit> =
                Result.failure(java.net.ConnectException("Connection refused"))
            override suspend fun scanWifi(): Result<List<AvailableWifiNetwork>> =
                Result.success(emptyList())
            override suspend fun configureWifi(ssid: String, password: String): Result<Unit> =
                Result.success(Unit)
        }
        val useCase = ProbeBoxHealthUseCase(fakeRepo)
        val result = useCase("http://192.168.0.171:8000/api/v1/")

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is java.net.ConnectException)
    }

    @Test
    fun `box health evaluates unhealthy correctly`() {
        val degradedHealth = BoxHealth(
            status = "degraded",
            api = "healthy",
            database = "healthy",
            dnsEngine = "unhealthy",
            activitySync = "stale"
        )
        assertFalse(degradedHealth.isHealthy)
        assertFalse(degradedHealth.isDnsEngineActive)
    }
}
