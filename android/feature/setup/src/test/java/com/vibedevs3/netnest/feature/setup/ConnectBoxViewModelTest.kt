package com.vibedevs3.netnest.feature.setup

import app.cash.turbine.test
import com.vibedevs3.netnest.core.ui.text.UiText
import com.vibedevs3.netnest.domain.auth.repository.AppSettingsRepository
import com.vibedevs3.netnest.domain.health.model.BoxHealth
import com.vibedevs3.netnest.domain.health.repository.HealthRepository
import com.vibedevs3.netnest.domain.health.usecase.ProbeBoxHealthUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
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
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class ConnectBoxViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private class FakeAppSettingsRepository : AppSettingsRepository {
        val storedUrl = MutableStateFlow<String?>(null)

        override val isOnboardingCompleted: Flow<Result<Boolean>>
            get() = MutableStateFlow(Result.success(true))

        override suspend fun setOnboardingCompleted(completed: Boolean): Result<Unit> = Result.success(Unit)

        override val boxBaseUrl: Flow<Result<String?>>
            get() = storedUrl.asStateFlow().map { Result.success(it) }

        override suspend fun getBoxBaseUrl(): Result<String?> = Result.success(storedUrl.value)

        override suspend fun setBoxBaseUrl(url: String): Result<Unit> {
            storedUrl.value = url
            return Result.success(Unit)
        }

        override suspend fun clearBoxBaseUrl(): Result<Unit> {
            storedUrl.value = null
            return Result.success(Unit)
        }
    }

    private class FakeHealthRepository : HealthRepository {
        var resultToReturn: Result<BoxHealth> = Result.success(
            BoxHealth(
                status = "healthy",
                api = "up",
                database = "up",
                dnsEngine = "up",
                activitySync = "up"
            )
        )

        var lastProbedUrl: String? = null

        override suspend fun probeHealth(candidateBaseUrl: String): Result<BoxHealth> {
            lastProbedUrl = candidateBaseUrl
            return resultToReturn
        }
    }

    private lateinit var appSettingsRepository: FakeAppSettingsRepository
    private lateinit var healthRepository: FakeHealthRepository
    private lateinit var probeBoxHealthUseCase: ProbeBoxHealthUseCase

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        appSettingsRepository = FakeAppSettingsRepository()
        healthRepository = FakeHealthRepository()
        probeBoxHealthUseCase = ProbeBoxHealthUseCase(healthRepository)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state loads configured box url and pre-fills host and port`() = runTest {
        appSettingsRepository.storedUrl.value = "http://192.168.0.171:8000/api/v1/"

        val viewModel = ConnectBoxViewModel(probeBoxHealthUseCase, appSettingsRepository)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("http://192.168.0.171:8000/api/v1/", state.configuredBoxUrl)
        assertEquals("192.168.0.171", state.hostInput)
        assertEquals("8000", state.portInput)
    }

    @Test
    fun `testConnection with blank host sets invalid url error`() = runTest {
        val viewModel = ConnectBoxViewModel(probeBoxHealthUseCase, appSettingsRepository)
        advanceUntilIdle()

        viewModel.onHostChanged("")
        viewModel.testConnection()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isTesting)
        assertNotNull(state.errorMessage)
        val error = state.errorMessage as UiText.StringResource
        assertEquals(R.string.connect_box_error_invalid_url, error.resId)
    }

    @Test
    fun `testConnection with valid host triggers probe and sets success`() = runTest {
        val viewModel = ConnectBoxViewModel(probeBoxHealthUseCase, appSettingsRepository)
        advanceUntilIdle()

        viewModel.onHostChanged("192.168.1.50")
        viewModel.onPortChanged("8000")
        viewModel.testConnection()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isTesting)
        assertNull(state.errorMessage)
        assertNotNull(state.probeResult)
        assertEquals("up", state.probeResult?.apiStatus)
        assertEquals(
            R.string.connect_box_status_healthy,
            (state.successMessage as UiText.StringResource).resId
        )
        assertEquals("http://192.168.1.50:8000/api/v1/", healthRepository.lastProbedUrl)
    }

    @Test
    fun `testConnection with unreachable host sets unreachable error`() = runTest {
        healthRepository.resultToReturn = Result.failure(IOException("Connection refused"))

        val viewModel = ConnectBoxViewModel(probeBoxHealthUseCase, appSettingsRepository)
        advanceUntilIdle()

        viewModel.onHostChanged("192.168.1.200")
        viewModel.testConnection()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isTesting)
        assertNotNull(state.errorMessage)
        assertEquals(
            R.string.connect_box_error_unreachable,
            (state.errorMessage as UiText.StringResource).resId
        )
    }

    @Test
    fun `saveAndConnect persists normalized url and emits ConnectionSaved event`() = runTest {
        val viewModel = ConnectBoxViewModel(probeBoxHealthUseCase, appSettingsRepository)
        advanceUntilIdle()

        viewModel.onHostChanged("192.168.0.171")
        viewModel.onPortChanged("8000")

        viewModel.events.test {
            viewModel.saveAndConnect()
            advanceUntilIdle()

            val event = awaitItem()
            assertTrue(event is ConnectBoxEvent.ConnectionSaved)
        }

        assertEquals("http://192.168.0.171:8000/api/v1/", appSettingsRepository.storedUrl.value)
        assertEquals("http://192.168.0.171:8000/api/v1/", viewModel.uiState.value.configuredBoxUrl)
    }

    @Test
    fun `saveAndConnect fails and does not persist when probe fails`() = runTest {
        healthRepository.resultToReturn = Result.failure(IOException("Host unreachable"))

        val viewModel = ConnectBoxViewModel(probeBoxHealthUseCase, appSettingsRepository)
        advanceUntilIdle()

        viewModel.onHostChanged("192.168.0.99")
        viewModel.onPortChanged("8000")

        viewModel.saveAndConnect()
        advanceUntilIdle()

        assertNull(appSettingsRepository.storedUrl.value)
        assertNotNull(viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `disconnectBox clears repository and updates state`() = runTest {
        appSettingsRepository.storedUrl.value = "http://192.168.0.171:8000/api/v1/"

        val viewModel = ConnectBoxViewModel(probeBoxHealthUseCase, appSettingsRepository)
        advanceUntilIdle()

        assertEquals("http://192.168.0.171:8000/api/v1/", viewModel.uiState.value.configuredBoxUrl)

        viewModel.disconnectBox()
        advanceUntilIdle()

        assertNull(appSettingsRepository.storedUrl.value)
        assertNull(viewModel.uiState.value.configuredBoxUrl)
    }
}
