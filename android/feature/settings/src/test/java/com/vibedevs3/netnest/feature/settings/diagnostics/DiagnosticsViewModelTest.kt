package com.vibedevs3.netnest.feature.settings.diagnostics

import app.cash.turbine.test
import com.vibedevs3.netnest.domain.auth.repository.AppSettingsRepository
import com.vibedevs3.netnest.domain.health.model.BoxHealth
import com.vibedevs3.netnest.domain.health.usecase.ProbeBoxHealthUseCase
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DiagnosticsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var appSettingsRepository: AppSettingsRepository
    private lateinit var probeBoxHealthUseCase: ProbeBoxHealthUseCase
    private val boxBaseUrlFlow = MutableStateFlow<Result<String?>>(Result.success(null))

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        appSettingsRepository = mockk {
            every { boxBaseUrl } returns boxBaseUrlFlow
        }
        probeBoxHealthUseCase = mockk()
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state when no box connected sets isBoxConnected false and isLoading false`() = runTest {
        val viewModel = DiagnosticsViewModel(appSettingsRepository, probeBoxHealthUseCase)
        advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertFalse(state.isBoxConnected)
            assertFalse(state.isLoading)
            assertNull(state.health)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `when box connected and probe succeeds updates health ui model`() = runTest {
        val sampleHealth = BoxHealth(
            status = "ok",
            api = "healthy",
            database = "healthy",
            dnsEngine = "running",
            activitySync = "healthy"
        )
        coEvery { probeBoxHealthUseCase("http://192.168.0.171:8000") } returns Result.success(sampleHealth)
        boxBaseUrlFlow.value = Result.success("http://192.168.0.171:8000")

        val viewModel = DiagnosticsViewModel(appSettingsRepository, probeBoxHealthUseCase)
        advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertTrue(state.isBoxConnected)
            assertFalse(state.isLoading)
            assertNotNull(state.health)
            val health = state.health!!
            assertTrue(health.isHealthy)
            assertTrue(health.isApiHealthy)
            assertTrue(health.isDatabaseHealthy)
            assertTrue(health.isDnsEngineHealthy)
            assertEquals("192.168.0.171:8000", health.hostAddress)
            assertNotNull(health.latencyMs)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `when box connected and probe fails updates errorMessage`() = runTest {
        coEvery { probeBoxHealthUseCase("http://192.168.0.171:8000") } returns Result.failure(Exception("Connection timeout"))
        boxBaseUrlFlow.value = Result.success("http://192.168.0.171:8000")

        val viewModel = DiagnosticsViewModel(appSettingsRepository, probeBoxHealthUseCase)
        advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertTrue(state.isBoxConnected)
            assertFalse(state.isLoading)
            assertNull(state.health)
            assertEquals("Connection timeout", state.errorMessage)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `loadDiagnostics with isPullToRefresh triggers refresh without blanking existing health`() = runTest {
        val sampleHealth = BoxHealth(
            status = "ok",
            api = "healthy",
            database = "healthy",
            dnsEngine = "running",
            activitySync = "healthy"
        )
        coEvery { probeBoxHealthUseCase("http://192.168.0.171:8000") } returns Result.success(sampleHealth)
        boxBaseUrlFlow.value = Result.success("http://192.168.0.171:8000")

        val viewModel = DiagnosticsViewModel(appSettingsRepository, probeBoxHealthUseCase)
        advanceUntilIdle()

        viewModel.loadDiagnostics(isPullToRefresh = true)
        advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertFalse(state.isRefreshing)
            assertNotNull(state.health)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
