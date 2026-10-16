package com.vibedevs3.netnest.feature.setup

import app.cash.turbine.test
import com.vibedevs3.netnest.core.ui.text.UiText
import com.vibedevs3.netnest.domain.auth.exception.AdminAlreadyExistsException
import com.vibedevs3.netnest.domain.auth.exception.BoxUnreachableException
import com.vibedevs3.netnest.domain.auth.exception.InvalidCredentialsException
import com.vibedevs3.netnest.domain.auth.exception.RateLimitedException
import com.vibedevs3.netnest.domain.auth.model.LocalAdminCredentials
import com.vibedevs3.netnest.domain.auth.model.LocalAdminSessionStatus
import com.vibedevs3.netnest.domain.auth.model.LocalAdminUser
import com.vibedevs3.netnest.domain.auth.repository.AppSettingsRepository
import com.vibedevs3.netnest.domain.auth.repository.AuthRepository
import com.vibedevs3.netnest.domain.auth.usecase.GetLocalAdminSessionUseCase
import com.vibedevs3.netnest.domain.auth.usecase.LoginLocalAdminUseCase
import com.vibedevs3.netnest.domain.auth.usecase.LogoutLocalAdminUseCase
import com.vibedevs3.netnest.domain.auth.usecase.SetupLocalAdminUseCase
import com.vibedevs3.netnest.domain.health.model.BoxHealth
import com.vibedevs3.netnest.domain.health.model.DiscoveredBox
import com.vibedevs3.netnest.domain.health.repository.BoxDiscoveryRepository
import com.vibedevs3.netnest.domain.health.repository.DiscoveryState
import com.vibedevs3.netnest.domain.health.repository.HealthRepository
import com.vibedevs3.netnest.domain.health.usecase.DiscoverBoxesUseCase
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
        var failSetBoxBaseUrl: Boolean = false

        override val isOnboardingCompleted: Flow<Result<Boolean>>
            get() = MutableStateFlow(Result.success(true))

        override suspend fun setOnboardingCompleted(completed: Boolean): Result<Unit> = Result.success(Unit)

        override val boxBaseUrl: Flow<Result<String?>>
            get() = storedUrl.asStateFlow().map { Result.success(it) }

        override suspend fun getBoxBaseUrl(): Result<String?> = Result.success(storedUrl.value)

        override suspend fun setBoxBaseUrl(url: String): Result<Unit> {
            if (failSetBoxBaseUrl) {
                return Result.failure(IOException("Failed to save box url"))
            }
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

    private class FakeBoxDiscoveryRepository : BoxDiscoveryRepository {
        val stateFlow = MutableStateFlow<DiscoveryState>(DiscoveryState.Idle)

        override fun discoverBoxes(): Flow<DiscoveryState> = stateFlow
    }

    private class FakeAuthRepository : AuthRepository {
        val statusFlow = MutableStateFlow<LocalAdminSessionStatus>(LocalAdminSessionStatus.Unauthenticated)
        var setupResult: Result<LocalAdminUser> = Result.success(LocalAdminUser(1, "admin"))
        var loginResult: Result<Unit> = Result.success(Unit)
        var getCurrentAdminResult: Result<LocalAdminUser> = Result.success(LocalAdminUser(1, "admin"))

        override val sessionStatus: Flow<LocalAdminSessionStatus> = statusFlow

        override suspend fun setup(credentials: LocalAdminCredentials): Result<LocalAdminUser> {
            return setupResult.also {
                if (it.isSuccess) {
                    statusFlow.value = LocalAdminSessionStatus.Authenticated(it.getOrThrow())
                }
            }
        }

        override suspend fun login(credentials: LocalAdminCredentials): Result<Unit> {
            return loginResult.also {
                if (it.isSuccess) {
                    statusFlow.value = LocalAdminSessionStatus.Authenticated(LocalAdminUser(1, credentials.username))
                }
            }
        }

        override suspend fun getCurrentAdmin(): Result<LocalAdminUser> {
            return getCurrentAdminResult.also {
                if (it.isSuccess) {
                    statusFlow.value = LocalAdminSessionStatus.Authenticated(it.getOrThrow())
                }
            }
        }

        override suspend fun logout() {
            statusFlow.value = LocalAdminSessionStatus.Unauthenticated
        }
    }

    private lateinit var appSettingsRepository: FakeAppSettingsRepository
    private lateinit var healthRepository: FakeHealthRepository
    private lateinit var boxDiscoveryRepository: FakeBoxDiscoveryRepository
    private lateinit var authRepository: FakeAuthRepository
    private lateinit var probeBoxHealthUseCase: ProbeBoxHealthUseCase
    private lateinit var discoverBoxesUseCase: DiscoverBoxesUseCase
    private lateinit var getLocalAdminSessionUseCase: GetLocalAdminSessionUseCase
    private lateinit var loginLocalAdminUseCase: LoginLocalAdminUseCase
    private lateinit var setupLocalAdminUseCase: SetupLocalAdminUseCase
    private lateinit var logoutLocalAdminUseCase: LogoutLocalAdminUseCase

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        appSettingsRepository = FakeAppSettingsRepository()
        healthRepository = FakeHealthRepository()
        boxDiscoveryRepository = FakeBoxDiscoveryRepository()
        authRepository = FakeAuthRepository()
        probeBoxHealthUseCase = ProbeBoxHealthUseCase(healthRepository)
        discoverBoxesUseCase = DiscoverBoxesUseCase(boxDiscoveryRepository)
        getLocalAdminSessionUseCase = GetLocalAdminSessionUseCase(authRepository)
        loginLocalAdminUseCase = LoginLocalAdminUseCase(authRepository)
        setupLocalAdminUseCase = SetupLocalAdminUseCase(authRepository)
        logoutLocalAdminUseCase = LogoutLocalAdminUseCase(authRepository)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(): ConnectBoxViewModel {
        return ConnectBoxViewModel(
            probeBoxHealthUseCase = probeBoxHealthUseCase,
            discoverBoxesUseCase = discoverBoxesUseCase,
            appSettingsRepository = appSettingsRepository,
            getLocalAdminSessionUseCase = getLocalAdminSessionUseCase,
            loginLocalAdminUseCase = loginLocalAdminUseCase,
            setupLocalAdminUseCase = setupLocalAdminUseCase,
            logoutLocalAdminUseCase = logoutLocalAdminUseCase
        )
    }

    @Test
    fun `initial state loads configured box url and pre-fills host and port`() = runTest {
        appSettingsRepository.storedUrl.value = "http://192.168.0.171:8000/api/v1/"

        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("http://192.168.0.171:8000/api/v1/", state.configuredBoxUrl)
        assertEquals("192.168.0.171", state.hostInput)
        assertEquals("8000", state.portInput)
    }

    @Test
    fun `auto-discovery emits discovered boxes and updates state`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        val sampleBoxes = listOf(
            DiscoveredBox(
                serviceName = "NetNest Box Living Room",
                hostAddress = "192.168.0.171",
                port = 8000,
                baseUrl = "http://192.168.0.171:8000/api/v1/",
                isVerified = true
            )
        )

        boxDiscoveryRepository.stateFlow.value = DiscoveryState.Scanning
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isScanning)

        boxDiscoveryRepository.stateFlow.value = DiscoveryState.Results(sampleBoxes)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isScanning)
        assertTrue(state.hasScanned)
        assertEquals(1, state.discoveredBoxes.size)
        assertEquals("NetNest Box Living Room", state.discoveredBoxes.first().serviceName)
        assertEquals("http://192.168.0.171:8000/api/v1/", state.discoveredBoxes.first().baseUrl)
    }

    @Test
    fun `connectToDiscoveredBox saves baseUrl and emits ConnectionSaved event`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        val box = DiscoveredBoxUiModel(
            serviceName = "NetNest Box",
            hostAddress = "192.168.0.171",
            port = 8000,
            baseUrl = "http://192.168.0.171:8000/api/v1/",
            isVerified = true
        )

        viewModel.events.test {
            viewModel.connectToDiscoveredBox(box)
            advanceUntilIdle()

            val event = awaitItem()
            assertTrue(event is ConnectBoxEvent.ConnectionSaved)
        }

        assertEquals("http://192.168.0.171:8000/api/v1/", appSettingsRepository.storedUrl.value)
        assertEquals("http://192.168.0.171:8000/api/v1/", viewModel.uiState.value.configuredBoxUrl)
    }

    @Test
    fun `connectToDiscoveredBox when repository save fails sets error and does not update configuredBoxUrl`() = runTest {
        appSettingsRepository.failSetBoxBaseUrl = true
        val viewModel = createViewModel()
        advanceUntilIdle()

        val box = DiscoveredBoxUiModel(
            serviceName = "NetNest Box",
            hostAddress = "192.168.0.171",
            port = 8000,
            baseUrl = "http://192.168.0.171:8000/api/v1/",
            isVerified = true
        )

        viewModel.connectToDiscoveredBox(box)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isSaving)
        assertNull(state.selectedBox)
        assertNull(appSettingsRepository.storedUrl.value)
        assertNull(state.configuredBoxUrl)
        assertNotNull(state.errorMessage)
        assertEquals("Failed to save box url", (state.errorMessage as UiText.DynamicString).value)
    }

    @Test
    fun `stopDiscovery cancels active scan and updates isScanning to false`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        boxDiscoveryRepository.stateFlow.value = DiscoveryState.Scanning
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isScanning)

        viewModel.stopDiscovery()
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isScanning)
    }

    @Test
    fun `testConnection with blank host sets invalid url error`() = runTest {
        val viewModel = createViewModel()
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
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onHostChanged("192.168.1.50")
        viewModel.onPortChanged("8000")
        viewModel.testConnection()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isTesting)
        assertNull(state.errorMessage)
        assertNotNull(state.probeResult)
        assertEquals("Operational", state.probeResult?.apiStatus)
        assertEquals(
            R.string.connect_box_status_healthy,
            (state.successMessage as UiText.StringResource).resId
        )
        assertEquals("http://192.168.1.50:8000/api/v1/", healthRepository.lastProbedUrl)
    }

    @Test
    fun `testConnection with unreachable host sets unreachable error`() = runTest {
        healthRepository.resultToReturn = Result.failure(IOException("Connection refused"))

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onHostChanged("192.168.1.200")
        viewModel.onPortChanged("8000")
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
        val viewModel = createViewModel()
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
    fun `disconnectBox clears repository and updates state`() = runTest {
        appSettingsRepository.storedUrl.value = "http://192.168.0.171:8000/api/v1/"

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals("http://192.168.0.171:8000/api/v1/", viewModel.uiState.value.configuredBoxUrl)

        viewModel.disconnectBox()
        advanceUntilIdle()

        assertNull(appSettingsRepository.storedUrl.value)
        assertNull(viewModel.uiState.value.configuredBoxUrl)
    }

    @Test
    fun `auto-discovery filters out candidate matching configured box url`() = runTest {
        appSettingsRepository.storedUrl.value = "http://192.168.0.171:8000/api/v1/"

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.startDiscoveryForAnotherBox()
        advanceUntilIdle()

        val sampleBoxes = listOf(
            DiscoveredBox(
                serviceName = "Configured Box",
                hostAddress = "192.168.0.171",
                port = 8000,
                baseUrl = "http://192.168.0.171:8000/api/v1/",
                isVerified = true
            ),
            DiscoveredBox(
                serviceName = "Second Box",
                hostAddress = "192.168.0.180",
                port = 8000,
                baseUrl = "http://192.168.0.180:8000/api/v1/",
                isVerified = true
            )
        )

        boxDiscoveryRepository.stateFlow.value = DiscoveryState.Results(sampleBoxes)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(1, state.discoveredBoxes.size)
        assertEquals("Second Box", state.discoveredBoxes.first().serviceName)
        assertEquals("http://192.168.0.180:8000/api/v1/", state.discoveredBoxes.first().baseUrl)
    }

    @Test
    fun `observeConfiguredBox filters existing discovered candidates matching newly configured url`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        val sampleBoxes = listOf(
            DiscoveredBox(
                serviceName = "NetNest Box",
                hostAddress = "192.168.0.171",
                port = 8000,
                baseUrl = "http://192.168.0.171:8000/api/v1/",
                isVerified = true
            )
        )
        boxDiscoveryRepository.stateFlow.value = DiscoveryState.Results(sampleBoxes)
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.discoveredBoxes.size)

        // Now box becomes configured
        appSettingsRepository.storedUrl.value = "http://192.168.0.171:8000/api/v1/"
        advanceUntilIdle()

        assertEquals(0, viewModel.uiState.value.discoveredBoxes.size)
    }

    @Test
    fun `connectToDiscoveredBox does not save and reports error when health probe fails`() = runTest {
        healthRepository.resultToReturn = Result.failure(IOException("Box unreachable"))
        val viewModel = createViewModel()
        advanceUntilIdle()

        val box = DiscoveredBoxUiModel(
            serviceName = "Faulty Box",
            hostAddress = "192.168.0.199",
            port = 8000,
            baseUrl = "http://192.168.0.199:8000/api/v1/",
            isVerified = false
        )

        viewModel.connectToDiscoveredBox(box)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isSaving)
        assertNull(state.selectedBox)
        assertNull(appSettingsRepository.storedUrl.value)
        assertNull(state.configuredBoxUrl)
        assertNotNull(state.errorMessage)
        assertEquals(
            R.string.connect_box_error_unreachable,
            (state.errorMessage as UiText.StringResource).resId
        )
    }

    @Test
    fun `saveAndConnect does not save and reports error when health probe fails`() = runTest {
        healthRepository.resultToReturn = Result.failure(IOException("Box unreachable"))
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onHostChanged("192.168.0.199")
        viewModel.onPortChanged("8000")

        viewModel.saveAndConnect()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isSaving)
        assertNull(appSettingsRepository.storedUrl.value)
        assertNull(state.configuredBoxUrl)
        assertNotNull(state.errorMessage)
        assertEquals(
            R.string.connect_box_error_unreachable,
            (state.errorMessage as UiText.StringResource).resId
        )
    }

    @Test
    fun `configured box connectionState transitions to REACHABLE when probe succeeds`() = runTest {
        appSettingsRepository.storedUrl.value = "http://192.168.0.171:8000/api/v1/"

        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(BoxConnectionState.REACHABLE, state.connectionState)
        assertEquals(BoxDiscoveryStatus.IDLE, state.discoveryStatus)
    }

    @Test
    fun `configured box connectionState transitions to UNREACHABLE when probe fails`() = runTest {
        healthRepository.resultToReturn = Result.failure(IOException("Host unreachable"))
        appSettingsRepository.storedUrl.value = "http://192.168.0.171:8000/api/v1/"

        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(BoxConnectionState.UNREACHABLE, state.connectionState)
    }

    @Test
    fun `retryConfiguredBoxConnection transitions state to CHECKING and then to REACHABLE`() = runTest {
        healthRepository.resultToReturn = Result.failure(IOException("Host unreachable"))
        appSettingsRepository.storedUrl.value = "http://192.168.0.171:8000/api/v1/"

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(BoxConnectionState.UNREACHABLE, viewModel.uiState.value.connectionState)

        healthRepository.resultToReturn = Result.success(
            BoxHealth(status = "healthy", api = "up", database = "up", dnsEngine = "up", activitySync = "up")
        )

        viewModel.retryConfiguredBoxConnection()
        advanceUntilIdle()

        assertEquals(BoxConnectionState.REACHABLE, viewModel.uiState.value.connectionState)
    }

    @Test
    fun `startDiscoveryForAnotherBox sets discoveryStatus SCANNING and triggers discovery`() = runTest {
        appSettingsRepository.storedUrl.value = "http://192.168.0.171:8000/api/v1/"

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(BoxDiscoveryStatus.IDLE, viewModel.uiState.value.discoveryStatus)

        viewModel.startDiscoveryForAnotherBox()
        boxDiscoveryRepository.stateFlow.value = DiscoveryState.Scanning
        advanceUntilIdle()

        assertEquals(BoxDiscoveryStatus.SCANNING, viewModel.uiState.value.discoveryStatus)
        assertTrue(viewModel.uiState.value.isScanning)
    }

    @Test
    fun `connectToDiscoveredBox stops active discovery and sets CANCELLED`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        val box = DiscoveredBoxUiModel(
            serviceName = "NetNest Box Living Room",
            hostAddress = "192.168.0.171",
            port = 8000,
            baseUrl = "http://192.168.0.171:8000/api/v1/",
            isVerified = true
        )

        viewModel.connectToDiscoveredBox(box)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isScanning)
        assertEquals(BoxDiscoveryStatus.CANCELLED, viewModel.uiState.value.discoveryStatus)
    }

    @Test
    fun `disconnectBox resets connectionState to NOT_CONFIGURED and discoveryStatus to IDLE`() = runTest {
        appSettingsRepository.storedUrl.value = "http://192.168.0.171:8000/api/v1/"

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(BoxConnectionState.REACHABLE, viewModel.uiState.value.connectionState)

        viewModel.disconnectBox()
        advanceUntilIdle()

        assertEquals(BoxConnectionState.NOT_CONFIGURED, viewModel.uiState.value.connectionState)
        assertEquals(BoxDiscoveryStatus.IDLE, viewModel.uiState.value.discoveryStatus)
    }

    @Test
    fun `initial state observes unauthenticated admin session`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isAdminAuthenticated)
        assertNull(state.adminUsername)
    }

    @Test
    fun `initial state observes authenticated admin session`() = runTest {
        authRepository.statusFlow.value = LocalAdminSessionStatus.Authenticated(LocalAdminUser(1, "admin"))

        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.isAdminAuthenticated)
        assertEquals("admin", state.adminUsername)
    }

    @Test
    fun `openAdminAuthSheet and dismissAdminAuthSheet updates modal visibility and mode`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.showAdminAuthSheet)

        viewModel.openAdminAuthSheet(AdminAuthMode.SETUP)
        assertEquals(true, viewModel.uiState.value.showAdminAuthSheet)
        assertEquals(AdminAuthMode.SETUP, viewModel.uiState.value.adminAuthMode)

        viewModel.dismissAdminAuthSheet()
        assertEquals(false, viewModel.uiState.value.showAdminAuthSheet)
        assertEquals("", viewModel.uiState.value.adminPasswordInput)
    }

    @Test
    fun `toggleAdminAuthMode alternates between LOGIN and SETUP mode and resets inputs`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.openAdminAuthSheet(AdminAuthMode.LOGIN)
        viewModel.onAdminPasswordChanged("secret123")
        assertEquals(AdminAuthMode.LOGIN, viewModel.uiState.value.adminAuthMode)

        viewModel.toggleAdminAuthMode()
        assertEquals(AdminAuthMode.SETUP, viewModel.uiState.value.adminAuthMode)
        assertEquals("", viewModel.uiState.value.adminPasswordInput)

        viewModel.toggleAdminAuthMode()
        assertEquals(AdminAuthMode.LOGIN, viewModel.uiState.value.adminAuthMode)
    }

    @Test
    fun `submitAdminAuth with setup validates password minimum length`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.openAdminAuthSheet(AdminAuthMode.SETUP)
        viewModel.onAdminPasswordChanged("short")
        viewModel.onAdminPasswordConfirmChanged("short")

        viewModel.submitAdminAuth()
        advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.adminAuthError)
        assertFalse(viewModel.uiState.value.isAdminAuthenticated)
    }

    @Test
    fun `submitAdminAuth with setup validates password match`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.openAdminAuthSheet(AdminAuthMode.SETUP)
        viewModel.onAdminPasswordChanged("password123")
        viewModel.onAdminPasswordConfirmChanged("password456")

        viewModel.submitAdminAuth()
        advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.adminAuthError)
        assertFalse(viewModel.uiState.value.isAdminAuthenticated)
    }

    @Test
    fun `submitAdminAuth with setup succeeds and authenticates admin`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.openAdminAuthSheet(AdminAuthMode.SETUP)
        viewModel.onAdminPasswordChanged("password123")
        viewModel.onAdminPasswordConfirmChanged("password123")

        viewModel.submitAdminAuth()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.showAdminAuthSheet)
        assertTrue(state.isAdminAuthenticated)
        assertEquals("admin", state.adminUsername)
        assertNull(state.adminAuthError)
    }

    @Test
    fun `submitAdminAuth with setup maps AdminAlreadyExistsException`() = runTest {
        authRepository.setupResult = Result.failure(AdminAlreadyExistsException("Admin already exists"))

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.openAdminAuthSheet(AdminAuthMode.SETUP)
        viewModel.onAdminPasswordChanged("password123")
        viewModel.onAdminPasswordConfirmChanged("password123")

        viewModel.submitAdminAuth()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNotNull(state.adminAuthError)
        assertFalse(state.isAdminAuthenticated)
    }

    @Test
    fun `submitAdminAuth with login succeeds and authenticates admin`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.openAdminAuthSheet(AdminAuthMode.LOGIN)
        viewModel.onAdminPasswordChanged("validPassword123")

        viewModel.submitAdminAuth()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.showAdminAuthSheet)
        assertTrue(state.isAdminAuthenticated)
        assertEquals("admin", state.adminUsername)
        assertNull(state.adminAuthError)
    }

    @Test
    fun `submitAdminAuth with login maps InvalidCredentialsException`() = runTest {
        authRepository.loginResult = Result.failure(InvalidCredentialsException("Invalid password"))

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.openAdminAuthSheet(AdminAuthMode.LOGIN)
        viewModel.onAdminPasswordChanged("wrongPassword")

        viewModel.submitAdminAuth()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNotNull(state.adminAuthError)
        assertFalse(state.isAdminAuthenticated)
    }

    @Test
    fun `submitAdminAuth with login maps RateLimitedException`() = runTest {
        authRepository.loginResult = Result.failure(RateLimitedException("Rate limit exceeded"))

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.openAdminAuthSheet(AdminAuthMode.LOGIN)
        viewModel.onAdminPasswordChanged("wrongPassword")

        viewModel.submitAdminAuth()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNotNull(state.adminAuthError)
        assertFalse(state.isAdminAuthenticated)
    }

    @Test
    fun `logoutAdmin clears admin authentication and updates state`() = runTest {
        authRepository.statusFlow.value = LocalAdminSessionStatus.Authenticated(LocalAdminUser(1, "admin"))

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isAdminAuthenticated)

        viewModel.logoutAdmin()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isAdminAuthenticated)
        assertNull(viewModel.uiState.value.adminUsername)
    }
}
