package com.vibedevs3.netnest.feature.settings.guide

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
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RouterDnsGuideViewModelTest {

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
    fun `extracts IP address correctly from boxBaseUrl`() = runTest {
        boxBaseUrlFlow.value = Result.success("http://192.168.0.171:8000")
        val viewModel = RouterDnsGuideViewModel(appSettingsRepository, probeBoxHealthUseCase)
        advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertEquals("192.168.0.171", state.boxIpAddress)
            assertTrue(state.isBoxConfigured)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `toggleStepCompleted adds and removes steps`() = runTest {
        val viewModel = RouterDnsGuideViewModel(appSettingsRepository, probeBoxHealthUseCase)
        advanceUntilIdle()

        viewModel.toggleStepCompleted(1)
        advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertTrue(state.completedSteps.contains(1))
            cancelAndIgnoreRemainingEvents()
        }

        viewModel.toggleStepCompleted(1)
        advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertFalse(state.completedSteps.contains(1))
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `verifyDnsEnforcement with active dns sets isDnsActive true`() = runTest {
        boxBaseUrlFlow.value = Result.success("http://192.168.0.171:8000")
        val sampleHealth = BoxHealth(
            status = "ok",
            api = "ok",
            database = "ok",
            dnsEngine = "running",
            activitySync = "ok"
        )
        coEvery { probeBoxHealthUseCase("http://192.168.0.171:8000") } returns Result.success(sampleHealth)

        val viewModel = RouterDnsGuideViewModel(appSettingsRepository, probeBoxHealthUseCase)
        advanceUntilIdle()

        viewModel.verifyDnsEnforcement()
        advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertFalse(state.isVerifyingDns)
            assertEquals(true, state.isDnsActive)
            assertEquals(null, state.verificationErrorMessage)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `verifyDnsEnforcement failure sets isDnsActive false and error message`() = runTest {
        boxBaseUrlFlow.value = Result.success("http://192.168.0.171:8000")
        coEvery { probeBoxHealthUseCase("http://192.168.0.171:8000") } returns Result.failure(Exception("Port 53 unreachable"))

        val viewModel = RouterDnsGuideViewModel(appSettingsRepository, probeBoxHealthUseCase)
        advanceUntilIdle()

        viewModel.verifyDnsEnforcement()
        advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertFalse(state.isVerifyingDns)
            assertEquals(false, state.isDnsActive)
            assertEquals("Port 53 unreachable", state.verificationErrorMessage)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
