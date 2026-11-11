package com.vibedevs3.netnest.feature.settings.guide

import app.cash.turbine.test
import com.vibedevs3.netnest.domain.auth.repository.AppSettingsRepository
import com.vibedevs3.netnest.domain.health.model.BoxHealth
import com.vibedevs3.netnest.domain.health.model.DnsDiagnosticReport
import com.vibedevs3.netnest.domain.health.model.DnsShieldStatus
import com.vibedevs3.netnest.domain.health.model.RouterBrand
import com.vibedevs3.netnest.domain.health.model.BoxSystemInfo
import com.vibedevs3.netnest.domain.health.usecase.DiagnoseDnsHealthUseCase
import com.vibedevs3.netnest.domain.health.usecase.GetSystemInfoUseCase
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
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RouterDnsGuideViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var appSettingsRepository: AppSettingsRepository
    private lateinit var probeBoxHealthUseCase: ProbeBoxHealthUseCase
    private lateinit var diagnoseDnsHealthUseCase: DiagnoseDnsHealthUseCase
    private lateinit var getSystemInfoUseCase: GetSystemInfoUseCase
    private val boxBaseUrlFlow = MutableStateFlow<Result<String?>>(Result.success(null))

    private val defaultDnsReport = DnsDiagnosticReport(
        status = DnsShieldStatus.UNKNOWN,
        activeDnsServers = listOf("192.168.1.1"),
        detectedRouterBrand = RouterBrand.TP_LINK,
        gatewayIp = "192.168.1.1",
        expectedBoxIp = null
    )

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        appSettingsRepository = mockk {
            every { boxBaseUrl } returns boxBaseUrlFlow
        }
        probeBoxHealthUseCase = mockk()
        diagnoseDnsHealthUseCase = mockk {
            coEvery { this@mockk.invoke(any()) } returns defaultDnsReport
        }
        getSystemInfoUseCase = mockk()
        coEvery { getSystemInfoUseCase() } returns Result.failure(Exception("offline"))
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel() = RouterDnsGuideViewModel(
        appSettingsRepository = appSettingsRepository,
        probeBoxHealthUseCase = probeBoxHealthUseCase,
        diagnoseDnsHealthUseCase = diagnoseDnsHealthUseCase,
        getSystemInfoUseCase = getSystemInfoUseCase
    )

    @Test
    fun `initial state starts unconfigured when boxBaseUrl is null`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertEquals("", state.boxIpAddress)
            assertFalse(state.isBoxConfigured)
            assertEquals("192.168.1.1", state.gatewayIp)
            assertEquals("TP-Link", state.routerBrand)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `prefers system info lan ip over management url`() = runTest {
        coEvery { getSystemInfoUseCase() } returns Result.success(
            BoxSystemInfo(
                boxName = "NetNest Box",
                lanIp = "192.168.1.50",
                dnsPort = 53,
                boxModel = "NetNest One",
                firmwareVersion = "1.0.0"
            )
        )
        boxBaseUrlFlow.value = Result.success("http://192.168.0.171:8000/api/v1/")
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertEquals("192.168.1.50", state.boxIpAddress)
            assertTrue(state.isBoxConfigured)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `extracts IP address correctly from boxBaseUrl`() = runTest {
        boxBaseUrlFlow.value = Result.success("http://192.168.0.171:8000")
        val viewModel = createViewModel()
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
        val viewModel = createViewModel()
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

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.verifyDnsEnforcement()
        advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertFalse(state.isVerifyingDns)
            assertEquals(true, state.isDnsActive)
            assertNull(state.verificationErrorMessage)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `verifyDnsEnforcement failure sets isDnsActive false and error message`() = runTest {
        boxBaseUrlFlow.value = Result.success("http://192.168.0.171:8000")
        coEvery { probeBoxHealthUseCase("http://192.168.0.171:8000") } returns Result.failure(Exception("Port 53 unreachable"))

        val viewModel = createViewModel()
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

    @Test
    fun `verifyDnsEnforcement without box fails immediately`() = runTest {
        boxBaseUrlFlow.value = Result.success(null)
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.verifyDnsEnforcement()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isDnsActive == true)
        assertEquals("No NetNest Box connected to verify", state.verificationErrorMessage)
    }
}
