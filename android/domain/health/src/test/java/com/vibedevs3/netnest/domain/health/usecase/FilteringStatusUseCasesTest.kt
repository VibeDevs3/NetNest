package com.vibedevs3.netnest.domain.health.usecase

import com.vibedevs3.netnest.domain.health.model.AvailableWifiNetwork
import com.vibedevs3.netnest.domain.health.model.BoxHealth
import com.vibedevs3.netnest.domain.health.model.BoxSystemInfo
import com.vibedevs3.netnest.domain.health.model.FilteringState
import com.vibedevs3.netnest.domain.health.repository.HealthRepository
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class FilteringStatusUseCasesTest {

    private class FakeHealthRepository(
        var filteringEnabledState: Boolean = true
    ) : HealthRepository {
        var pausedUntil: String? = null
        var lastPauseDuration: Int? = null

        override suspend fun probeHealth(candidateBaseUrl: String): Result<BoxHealth> {
            return Result.success(
                BoxHealth("ok", "healthy", "healthy", "healthy", "healthy", filteringEnabledState)
            )
        }

        override suspend fun getFilteringStatus(): Result<Boolean> {
            return Result.success(filteringEnabledState)
        }

        override suspend fun setFilteringStatus(enabled: Boolean): Result<Boolean> {
            filteringEnabledState = enabled
            pausedUntil = null
            return Result.success(enabled)
        }

        override suspend fun getFilteringState(): Result<FilteringState> =
            Result.success(FilteringState(filteringEnabledState, pausedUntil))

        override suspend fun pauseFiltering(durationMinutes: Int): Result<FilteringState> {
            lastPauseDuration = durationMinutes
            filteringEnabledState = false
            pausedUntil = "2026-10-27T11:30:00Z"
            return Result.success(FilteringState(false, pausedUntil))
        }

        override suspend fun resumeFiltering(): Result<FilteringState> {
            filteringEnabledState = true
            pausedUntil = null
            return Result.success(FilteringState(true, null))
        }

        var factoryResetCalled = false
        var factoryResetResult: Result<Unit> = Result.success(Unit)

        override suspend fun getSystemInfo(): Result<BoxSystemInfo> = Result.success(
            BoxSystemInfo(
                boxName = "NetNest Box",
                lanIp = "192.168.0.10",
                dnsPort = 53,
                dnsEngineVersion = "0.107.52",
                dnsLatencyMs = null,
                filtering = FilteringState(filteringEnabledState, pausedUntil)
            )
        )

        override suspend fun factoryReset(): Result<Unit> {
            factoryResetCalled = true
            return factoryResetResult
        }

        override suspend fun scanWifi(): Result<List<AvailableWifiNetwork>> =
            Result.success(emptyList())

        override suspend fun configureWifi(ssid: String, password: String): Result<Unit> =
            Result.success(Unit)
    }

    @Test
    fun `GetFilteringStatusUseCase returns current filtering status`() = runTest {
        val repo = FakeHealthRepository(filteringEnabledState = true)
        val useCase = GetFilteringStatusUseCase(repo)

        val result = useCase()
        assertTrue(result.isSuccess)
        assertEquals(true, result.getOrNull())
    }

    @Test
    fun `SetFilteringStatusUseCase updates filtering status`() = runTest {
        val repo = FakeHealthRepository(filteringEnabledState = true)
        val useCase = SetFilteringStatusUseCase(repo)

        val result = useCase(false)
        assertTrue(result.isSuccess)
        assertEquals(false, result.getOrNull())
        assertEquals(false, repo.filteringEnabledState)
    }

    @Test
    fun `PauseFilteringUseCase delegates duration and returns server expiry`() = runTest {
        val repo = FakeHealthRepository()
        val useCase = PauseFilteringUseCase(repo)

        val result = useCase(30)

        assertTrue(result.isSuccess)
        assertEquals(30, repo.lastPauseDuration)
        assertEquals(false, result.getOrNull()?.enabled)
        assertEquals("2026-10-27T11:30:00Z", result.getOrNull()?.pausedUntil)
        assertTrue(result.getOrNull()?.hasScheduledPause == true)
    }

    @Test
    fun `PauseFilteringUseCase rejects out-of-contract durations without calling the box`() = runTest {
        val repo = FakeHealthRepository()
        val useCase = PauseFilteringUseCase(repo)

        assertTrue(useCase(0).isFailure)
        assertTrue(useCase(1441).isFailure)
        assertEquals(null, repo.lastPauseDuration)
    }

    @Test
    fun `ResumeFilteringUseCase clears pause state`() = runTest {
        val repo = FakeHealthRepository(filteringEnabledState = false)
        repo.pausedUntil = "2026-10-27T11:30:00Z"
        val useCase = ResumeFilteringUseCase(repo)

        val result = useCase()

        assertTrue(result.isSuccess)
        assertEquals(true, result.getOrNull()?.enabled)
        assertEquals(null, result.getOrNull()?.pausedUntil)
        assertEquals(true, repo.filteringEnabledState)
    }

    @Test
    fun `GetSystemInfoUseCase keeps unknown latency as null`() = runTest {
        val repo = FakeHealthRepository()
        val useCase = GetSystemInfoUseCase(repo)

        val result = useCase()

        assertTrue(result.isSuccess)
        assertEquals(null, result.getOrNull()?.dnsLatencyMs)
        assertEquals("NetNest Box", result.getOrNull()?.boxName)
    }

    @Test
    fun `FactoryResetBoxUseCase delegates to repository`() = runTest {
        val repo = FakeHealthRepository()
        val useCase = FactoryResetBoxUseCase(repo)

        val result = useCase()
        assertTrue(result.isSuccess)
        assertTrue(repo.factoryResetCalled)
    }
}
