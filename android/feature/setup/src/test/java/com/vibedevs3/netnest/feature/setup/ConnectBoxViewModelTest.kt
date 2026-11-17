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
import com.vibedevs3.netnest.domain.auth.usecase.ChangeLocalAdminPasswordUseCase
import com.vibedevs3.netnest.domain.auth.usecase.CheckBoxInitializedUseCase
import com.vibedevs3.netnest.domain.auth.usecase.GetLocalAdminSessionUseCase
import com.vibedevs3.netnest.domain.auth.usecase.LoginLocalAdminUseCase
import com.vibedevs3.netnest.domain.auth.usecase.LogoutLocalAdminUseCase
import com.vibedevs3.netnest.domain.auth.usecase.SetupLocalAdminUseCase
import com.vibedevs3.netnest.domain.health.model.BoxHealth
import com.vibedevs3.netnest.domain.health.model.DiscoveredBox
import com.vibedevs3.netnest.domain.health.repository.BoxDiscoveryRepository
import com.vibedevs3.netnest.domain.health.repository.DiscoveryState
import com.vibedevs3.netnest.domain.health.repository.HealthRepository
import com.vibedevs3.netnest.domain.health.repository.LiteBoxLocator
import com.vibedevs3.netnest.domain.health.repository.LiteSetupNetworkController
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

        var lastFlavor: String? = null
        override suspend fun setBoxFlavor(flavor: String): Result<Unit> {
            lastFlavor = flavor
            return Result.success(Unit)
        }

        var candidateUrl: String? = null
        override fun setCandidateBaseUrl(url: String?) {
            candidateUrl = url
        }
        override fun getCandidateBaseUrl(): String? = candidateUrl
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

        override suspend fun getFilteringStatus(): Result<Boolean> = Result.success(true)

        override suspend fun setFilteringStatus(enabled: Boolean): Result<Boolean> = Result.success(enabled)

        override suspend fun getFilteringState(): Result<com.vibedevs3.netnest.domain.health.model.FilteringState> =
            Result.success(com.vibedevs3.netnest.domain.health.model.FilteringState(enabled = true))

        override suspend fun pauseFiltering(
            durationMinutes: Int
        ): Result<com.vibedevs3.netnest.domain.health.model.FilteringState> =
            Result.success(
                com.vibedevs3.netnest.domain.health.model.FilteringState(
                    enabled = false,
                    pausedUntil = "2026-10-27T11:30:00Z"
                )
            )

        override suspend fun resumeFiltering(): Result<com.vibedevs3.netnest.domain.health.model.FilteringState> =
            Result.success(com.vibedevs3.netnest.domain.health.model.FilteringState(enabled = true))

        override suspend fun getSystemInfo(): Result<com.vibedevs3.netnest.domain.health.model.BoxSystemInfo> =
            Result.failure(UnsupportedOperationException("Not used in this test"))

        override suspend fun factoryReset(): Result<Unit> =
            Result.failure(UnsupportedOperationException("Not used in this test"))

        override suspend fun scanWifi(): Result<List<com.vibedevs3.netnest.domain.health.model.AvailableWifiNetwork>> =
            Result.success(listOf(com.vibedevs3.netnest.domain.health.model.AvailableWifiNetwork("HomeWifi", -60, true)))

        override suspend fun configureWifi(ssid: String, password: String): Result<Unit> =
            Result.success(Unit)
    }

    private class FakeBoxDiscoveryRepository : BoxDiscoveryRepository {
        val stateFlow = MutableStateFlow<DiscoveryState>(DiscoveryState.Idle)

        override fun discoverBoxes(): Flow<DiscoveryState> = stateFlow
    }

    private class FakeLiteSetupNetworkController : LiteSetupNetworkController {
        var joinResult: Result<Unit> = Result.success(Unit)
        var joined = false
        val suggestedNetworks = mutableListOf<Pair<String, String>>()
        var homeNetworkAvailable = true

        override suspend fun joinSetupAccessPoint(timeoutMs: Long): Result<Unit> =
            joinResult.also { if (it.isSuccess) joined = true }

        override fun releaseSetupAccessPoint() {
            joined = false
        }

        override fun isBoundToSetupAccessPoint(): Boolean = joined

        override fun currentWifiSsid(): String? = "HomeWifi"

        override fun setupAccessPointBaseUrl(): String = "http://192.168.4.1:80/api/v1/"

        override fun suggestHomeNetwork(ssid: String, password: String) {
            suggestedNetworks += ssid to password
        }

        override suspend fun awaitHomeNetwork(timeoutMs: Long): Boolean = homeNetworkAvailable

        override fun lanHosts(): List<String> = listOf("192.168.0.171")
    }

    private class FakeLiteBoxLocator : LiteBoxLocator {
        var result: Result<DiscoveredBox> = Result.success(
            DiscoveredBox(
                serviceName = "NetNest Lite",
                hostAddress = "netnest-lite.local",
                port = 80,
                baseUrl = "http://netnest-lite.local:80/api/v1/",
                isVerified = true,
                model = "NetNest Lite"
            )
        )

        override suspend fun locateProvisionedLite(
            excludeBaseUrls: Set<String>,
            timeoutMs: Long
        ): Result<DiscoveredBox> = result
    }

    private class FakeAuthRepository : AuthRepository {
        val statusFlow = MutableStateFlow<LocalAdminSessionStatus>(LocalAdminSessionStatus.Unauthenticated)
        var setupResult: Result<LocalAdminUser> = Result.success(LocalAdminUser(1, "admin"))
        var loginResult: Result<Unit> = Result.success(Unit)
        var getCurrentAdminResult: Result<LocalAdminUser> = Result.failure(InvalidCredentialsException("Not authenticated"))
        var isInitializedResult: Result<Boolean> = Result.success(false)
        var changePasswordResult: Result<Unit> = Result.success(Unit)

        override val sessionStatus: Flow<LocalAdminSessionStatus> = statusFlow

        override suspend fun setup(credentials: LocalAdminCredentials): Result<LocalAdminUser> {
            return setupResult.also {
                if (it.isSuccess) {
                    val user = it.getOrThrow()
                    getCurrentAdminResult = Result.success(user)
                    statusFlow.value = LocalAdminSessionStatus.Authenticated(user)
                }
            }
        }

        override suspend fun login(credentials: LocalAdminCredentials): Result<Unit> {
            return loginResult.also {
                if (it.isSuccess) {
                    val user = LocalAdminUser(1, credentials.username)
                    getCurrentAdminResult = Result.success(user)
                    statusFlow.value = LocalAdminSessionStatus.Authenticated(user)
                }
            }
        }

        override suspend fun getCurrentAdmin(): Result<LocalAdminUser> {
            val currentStatus = statusFlow.value
            if (currentStatus is LocalAdminSessionStatus.Authenticated && getCurrentAdminResult.isFailure) {
                return Result.success(currentStatus.admin)
            }
            return getCurrentAdminResult.also {
                if (it.isSuccess) {
                    statusFlow.value = LocalAdminSessionStatus.Authenticated(it.getOrThrow())
                }
            }
        }

        override suspend fun logout() {
            getCurrentAdminResult = Result.failure(InvalidCredentialsException("Logged out"))
            statusFlow.value = LocalAdminSessionStatus.Unauthenticated
        }

        override suspend fun isInitialized(): Result<Boolean> = isInitializedResult

        override suspend fun changePassword(currentPassword: String, newPassword: String): Result<Unit> = changePasswordResult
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
    private lateinit var checkBoxInitializedUseCase: CheckBoxInitializedUseCase
    private lateinit var changeLocalAdminPasswordUseCase: ChangeLocalAdminPasswordUseCase
    private lateinit var liteSetupNetworkController: FakeLiteSetupNetworkController
    private lateinit var liteBoxLocator: FakeLiteBoxLocator

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        appSettingsRepository = FakeAppSettingsRepository()
        healthRepository = FakeHealthRepository()
        boxDiscoveryRepository = FakeBoxDiscoveryRepository()
        authRepository = FakeAuthRepository()
        liteSetupNetworkController = FakeLiteSetupNetworkController()
        liteBoxLocator = FakeLiteBoxLocator()
        probeBoxHealthUseCase = ProbeBoxHealthUseCase(healthRepository)
        discoverBoxesUseCase = DiscoverBoxesUseCase(boxDiscoveryRepository)
        getLocalAdminSessionUseCase = GetLocalAdminSessionUseCase(authRepository)
        loginLocalAdminUseCase = LoginLocalAdminUseCase(authRepository)
        setupLocalAdminUseCase = SetupLocalAdminUseCase(authRepository)
        logoutLocalAdminUseCase = LogoutLocalAdminUseCase(authRepository)
        checkBoxInitializedUseCase = CheckBoxInitializedUseCase(authRepository)
        changeLocalAdminPasswordUseCase = ChangeLocalAdminPasswordUseCase(authRepository)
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
            logoutLocalAdminUseCase = logoutLocalAdminUseCase,
            checkBoxInitializedUseCase = checkBoxInitializedUseCase,
            changeLocalAdminPasswordUseCase = changeLocalAdminPasswordUseCase,
            scanWifiUseCase = com.vibedevs3.netnest.domain.health.usecase.ScanWifiUseCase(healthRepository),
            configureWifiUseCase = com.vibedevs3.netnest.domain.health.usecase.ConfigureWifiUseCase(healthRepository),
            liteSetupNetworkController = liteSetupNetworkController,
            liteBoxLocator = liteBoxLocator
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

        viewModel.startDiscovery()
        advanceUntilIdle()

        val sampleBoxes = listOf(
            DiscoveredBox(
                serviceName = "NetNest Box Living Room",
                hostAddress = "192.168.0.171",
                port = 8000,
                baseUrl = "http://192.168.0.171:8000/api/v1/",
                isVerified = true,
                model = "NetNest One"
            )
        )

        boxDiscoveryRepository.stateFlow.value = DiscoveryState.Scanning
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isScanning)
        assertEquals(SetupWizardStep.RADAR_SCANNING, viewModel.uiState.value.wizardStep)

        boxDiscoveryRepository.stateFlow.value = DiscoveryState.Results(sampleBoxes)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isScanning)
        assertTrue(state.hasScanned)
        assertEquals(SetupWizardStep.CANDIDATES_DISCOVERED, state.wizardStep)
        assertEquals(1, state.discoveredBoxes.size)
        assertEquals("NetNest Box Living Room", state.discoveredBoxes.first().serviceName)
        assertEquals("NetNest One", state.discoveredBoxes.first().model)
        assertEquals("http://192.168.0.171:8000/api/v1/", state.discoveredBoxes.first().baseUrl)
    }

    @Test
    fun `connectToDiscoveredBox saves baseUrl and emits ConnectionSaved event`() = runTest {
        authRepository.isInitializedResult = Result.success(true)
        authRepository.statusFlow.value = LocalAdminSessionStatus.Authenticated(LocalAdminUser(1, "admin"))
        authRepository.getCurrentAdminResult = Result.success(LocalAdminUser(1, "admin"))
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
        authRepository.isInitializedResult = Result.success(true)
        authRepository.statusFlow.value = LocalAdminSessionStatus.Authenticated(LocalAdminUser(1, "admin"))
        authRepository.getCurrentAdminResult = Result.success(LocalAdminUser(1, "admin"))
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

        viewModel.startDiscovery()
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
        authRepository.isInitializedResult = Result.success(true)
        authRepository.statusFlow.value = LocalAdminSessionStatus.Authenticated(LocalAdminUser(1, "admin"))
        authRepository.getCurrentAdminResult = Result.success(LocalAdminUser(1, "admin"))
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

        viewModel.startDiscovery()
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

    @Test
    fun `connectToDiscoveredBox routes to SECURE_NEW_BOX when box is not initialized`() = runTest {
        authRepository.isInitializedResult = Result.success(false)
        authRepository.statusFlow.value = LocalAdminSessionStatus.Unauthenticated
        val viewModel = createViewModel()
        advanceUntilIdle()

        val candidate = DiscoveredBoxUiModel(
            serviceName = "NetNest Box",
            hostAddress = "192.168.0.171",
            port = 8000,
            baseUrl = "http://192.168.0.171:8000/api/v1/",
            isVerified = true
        )

        viewModel.connectToDiscoveredBox(candidate)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(SetupWizardStep.SECURE_NEW_BOX, state.wizardStep)
        assertFalse(state.isSaving)
        assertNull(state.errorMessage)
    }

    @Test
    fun `connectToDiscoveredBox routes to ENTER_BOX_PASSCODE when box is already initialized`() = runTest {
        authRepository.isInitializedResult = Result.success(true)
        authRepository.statusFlow.value = LocalAdminSessionStatus.Unauthenticated
        val viewModel = createViewModel()
        advanceUntilIdle()

        val candidate = DiscoveredBoxUiModel(
            serviceName = "NetNest Box",
            hostAddress = "192.168.0.171",
            port = 8000,
            baseUrl = "http://192.168.0.171:8000/api/v1/",
            isVerified = true
        )

        viewModel.connectToDiscoveredBox(candidate)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(SetupWizardStep.ENTER_BOX_PASSCODE, state.wizardStep)
        assertFalse(state.isSaving)
        assertNull(state.errorMessage)
    }

    @Test
    fun `submitCreatePasscode rejects short and mismatched passwords`() = runTest {
        authRepository.isInitializedResult = Result.success(false)
        val viewModel = createViewModel()
        advanceUntilIdle()

        val candidate = DiscoveredBoxUiModel(
            serviceName = "NetNest Box",
            hostAddress = "192.168.0.171",
            port = 8000,
            baseUrl = "http://192.168.0.171:8000/api/v1/",
            isVerified = true
        )
        viewModel.connectToDiscoveredBox(candidate)
        advanceUntilIdle()

        // Short password (< 8 chars)
        viewModel.onAdminPasswordChanged("short")
        viewModel.onAdminPasswordConfirmChanged("short")
        viewModel.submitCreatePasscode()
        advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.adminAuthError)

        // Mismatched passwords
        viewModel.onAdminPasswordChanged("password123")
        viewModel.onAdminPasswordConfirmChanged("password456")
        viewModel.submitCreatePasscode()
        advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.adminAuthError)
    }

    @Test
    fun `submitCreatePasscode succeeds and transitions to ACTIVE_CONNECTED`() = runTest {
        authRepository.isInitializedResult = Result.success(false)
        val viewModel = createViewModel()
        advanceUntilIdle()

        val candidate = DiscoveredBoxUiModel(
            serviceName = "NetNest Box",
            hostAddress = "192.168.0.171",
            port = 8000,
            baseUrl = "http://192.168.0.171:8000/api/v1/",
            isVerified = true
        )
        viewModel.connectToDiscoveredBox(candidate)
        advanceUntilIdle()

        viewModel.onAdminPasswordChanged("securePassword123")
        viewModel.onAdminPasswordConfirmChanged("securePassword123")

        viewModel.submitCreatePasscode()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(SetupWizardStep.ACTIVE_CONNECTED, state.wizardStep)
        assertTrue(state.isAdminAuthenticated)
        assertEquals("http://192.168.0.171:8000/api/v1/", appSettingsRepository.storedUrl.value)
        assertNull(state.adminAuthError)
    }

    @Test
    fun `submitEnterPasscode validates blank password`() = runTest {
        authRepository.isInitializedResult = Result.success(true)
        val viewModel = createViewModel()
        advanceUntilIdle()

        val candidate = DiscoveredBoxUiModel(
            serviceName = "NetNest Box",
            hostAddress = "192.168.0.171",
            port = 8000,
            baseUrl = "http://192.168.0.171:8000/api/v1/",
            isVerified = true
        )
        viewModel.connectToDiscoveredBox(candidate)
        advanceUntilIdle()

        viewModel.onAdminPasswordChanged("")
        viewModel.submitEnterPasscode()
        advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.adminAuthError)
        assertFalse(viewModel.uiState.value.isAdminAuthenticated)
    }

    @Test
    fun `submitEnterPasscode succeeds and transitions to ACTIVE_CONNECTED`() = runTest {
        authRepository.isInitializedResult = Result.success(true)
        val viewModel = createViewModel()
        advanceUntilIdle()

        val candidate = DiscoveredBoxUiModel(
            serviceName = "NetNest Box",
            hostAddress = "192.168.0.171",
            port = 8000,
            baseUrl = "http://192.168.0.171:8000/api/v1/",
            isVerified = true
        )
        viewModel.connectToDiscoveredBox(candidate)
        advanceUntilIdle()

        viewModel.onAdminPasswordChanged("correctPasscode123")
        viewModel.submitEnterPasscode()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(SetupWizardStep.ACTIVE_CONNECTED, state.wizardStep)
        assertTrue(state.isAdminAuthenticated)
        assertEquals("http://192.168.0.171:8000/api/v1/", appSettingsRepository.storedUrl.value)
        assertNull(state.adminAuthError)
    }

    @Test
    fun `submitEnterPasscode maps InvalidCredentialsException`() = runTest {
        authRepository.isInitializedResult = Result.success(true)
        authRepository.loginResult = Result.failure(InvalidCredentialsException("Invalid passcode"))
        val viewModel = createViewModel()
        advanceUntilIdle()

        val candidate = DiscoveredBoxUiModel(
            serviceName = "NetNest Box",
            hostAddress = "192.168.0.171",
            port = 8000,
            baseUrl = "http://192.168.0.171:8000/api/v1/",
            isVerified = true
        )
        viewModel.connectToDiscoveredBox(candidate)
        advanceUntilIdle()

        viewModel.onAdminPasswordChanged("wrongPasscode")
        viewModel.submitEnterPasscode()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNotNull(state.adminAuthError)
        assertFalse(state.isAdminAuthenticated)
    }

    @Test
    fun `submitChangePasscode validates matching new passwords`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.openChangePasscodeDialog()
        viewModel.onCurrentPasswordChanged("oldPass123")
        viewModel.onNewPasswordChanged("newPass123")
        viewModel.onNewPasswordConfirmChanged("mismatchPass")

        viewModel.submitChangePasscode()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.showChangePasscodeDialog)
        assertNotNull(state.changePasscodeError)
    }

    @Test
    fun `submitChangePasscode succeeds and dismisses dialog`() = runTest {
        authRepository.changePasswordResult = Result.success(Unit)
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.openChangePasscodeDialog()
        viewModel.onCurrentPasswordChanged("oldPass123")
        viewModel.onNewPasswordChanged("newSecurePass123")
        viewModel.onNewPasswordConfirmChanged("newSecurePass123")

        viewModel.submitChangePasscode()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.showChangePasscodeDialog)
        assertNull(state.changePasscodeError)
        assertNotNull(state.successMessage)
    }

    @Test
    fun `submitChangePasscode handles invalid current password error`() = runTest {
        authRepository.changePasswordResult = Result.failure(InvalidCredentialsException("Current password incorrect"))
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.openChangePasscodeDialog()
        viewModel.onCurrentPasswordChanged("wrongOldPass")
        viewModel.onNewPasswordChanged("newSecurePass123")
        viewModel.onNewPasswordConfirmChanged("newSecurePass123")

        viewModel.submitChangePasscode()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.showChangePasscodeDialog)
        assertNotNull(state.changePasscodeError)
    }

    @Test
    fun `startPasscodeAuth routes to SECURE_NEW_BOX when box is not initialized`() = runTest {
        authRepository.isInitializedResult = Result.success(false)
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.startPasscodeAuth()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(SetupWizardStep.SECURE_NEW_BOX, state.wizardStep)
        assertEquals("", state.adminPasswordInput)
        assertEquals("", state.adminPasswordConfirmInput)
        assertNull(state.adminAuthError)
    }

    @Test
    fun `startPasscodeAuth routes to ENTER_BOX_PASSCODE when box is already initialized`() = runTest {
        authRepository.isInitializedResult = Result.success(true)
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.startPasscodeAuth()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(SetupWizardStep.ENTER_BOX_PASSCODE, state.wizardStep)
        assertEquals("", state.adminPasswordInput)
        assertNull(state.adminAuthError)
    }

    @Test
    fun `startPasscodeAuth reports error when checkBoxInitialized fails`() = runTest {
        authRepository.isInitializedResult = Result.failure(BoxUnreachableException("Box unreachable"))
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.startPasscodeAuth()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNotNull(state.errorMessage)
        assertEquals(R.string.connect_box_admin_error_unreachable, (state.errorMessage as UiText.StringResource).resId)
    }

    @Test
    fun `connectToDiscoveredBox with NetNest Lite sets esp32 flavor and transitions to ENTER_BOX_PASSCODE`() = runTest {
        authRepository.isInitializedResult = Result.success(true)
        val liteCandidate = DiscoveredBoxUiModel(
            serviceName = "NetNest Lite",
            hostAddress = "192.168.0.147",
            port = 8000,
            baseUrl = "http://192.168.0.147:8000/api/v1/",
            isVerified = true,
            model = "NetNest Lite"
        )
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.connectToDiscoveredBox(liteCandidate)
        advanceUntilIdle()

        assertNull(appSettingsRepository.storedUrl.value)
        assertEquals("http://192.168.0.147:8000/api/v1/", appSettingsRepository.candidateUrl)
        assertEquals("esp32", viewModel.uiState.value.candidateFlavor)
        assertEquals(SetupWizardStep.ENTER_BOX_PASSCODE, viewModel.uiState.value.wizardStep)
        assertEquals(BoxConnectionState.REACHABLE, viewModel.uiState.value.connectionState)

        viewModel.onAdminPasswordChanged("correctPasscode123")
        viewModel.submitEnterPasscode()
        advanceUntilIdle()

        assertEquals("http://192.168.0.147:8000/api/v1/", appSettingsRepository.storedUrl.value)
        assertEquals("esp32", appSettingsRepository.lastFlavor)
        assertNull(appSettingsRepository.candidateUrl)
        assertEquals(SetupWizardStep.ACTIVE_CONNECTED, viewModel.uiState.value.wizardStep)
    }

    @Test
    fun `connectToDiscoveredBox with NetNest Lite sets esp32 flavor and transitions to SECURE_NEW_BOX when uninitialized`() = runTest {
        authRepository.isInitializedResult = Result.success(false)
        val liteCandidate = DiscoveredBoxUiModel(
            serviceName = "NetNest Lite",
            hostAddress = "192.168.0.147",
            port = 8000,
            baseUrl = "http://192.168.0.147:8000/api/v1/",
            isVerified = true,
            model = "NetNest Lite"
        )
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.connectToDiscoveredBox(liteCandidate)
        advanceUntilIdle()

        assertNull(appSettingsRepository.storedUrl.value)
        assertEquals("http://192.168.0.147:8000/api/v1/", appSettingsRepository.candidateUrl)
        assertEquals("esp32", viewModel.uiState.value.candidateFlavor)
        assertEquals(SetupWizardStep.SECURE_NEW_BOX, viewModel.uiState.value.wizardStep)
        assertEquals(BoxConnectionState.REACHABLE, viewModel.uiState.value.connectionState)

        viewModel.onAdminPasswordChanged("newSecurePasscode123")
        viewModel.onAdminPasswordConfirmChanged("newSecurePasscode123")
        viewModel.submitCreatePasscode()
        advanceUntilIdle()

        assertEquals("http://192.168.0.147:8000/api/v1/", appSettingsRepository.storedUrl.value)
        assertEquals("esp32", appSettingsRepository.lastFlavor)
        assertNull(appSettingsRepository.candidateUrl)
        assertEquals(SetupWizardStep.ACTIVE_CONNECTED, viewModel.uiState.value.wizardStep)
    }

    @Test
    fun `backing out from passcode setup clears candidate and leaves DataStore unpolluted`() = runTest {
        authRepository.isInitializedResult = Result.success(true)
        val candidate = DiscoveredBoxUiModel(
            serviceName = "NetNest Lite",
            hostAddress = "192.168.0.147",
            port = 8000,
            baseUrl = "http://192.168.0.147:8000/api/v1/",
            isVerified = true,
            model = "NetNest Lite"
        )
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.connectToDiscoveredBox(candidate)
        advanceUntilIdle()

        assertEquals(SetupWizardStep.ENTER_BOX_PASSCODE, viewModel.uiState.value.wizardStep)
        assertNull(appSettingsRepository.storedUrl.value)
        assertNotNull(appSettingsRepository.candidateUrl)

        viewModel.backFromPasscodeSetup()
        advanceUntilIdle()

        assertNull(appSettingsRepository.storedUrl.value)
        assertNull(appSettingsRepository.candidateUrl)
        assertNull(viewModel.uiState.value.candidateBaseUrl)
    }

    @Test
    fun `startLiteSetup joins the setup access point and opens provisioning with port 80`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.startLiteSetup()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(SetupWizardStep.PROVISION_LITE_WIFI, state.wizardStep)
        assertTrue(state.isSetupAccessPointJoined)
        assertFalse(state.isJoiningSetupAccessPoint)
        assertTrue(liteSetupNetworkController.joined)
        assertEquals("http://192.168.4.1:80/api/v1/", appSettingsRepository.candidateUrl)
        assertEquals(1, state.availableWifiNetworks.size)
        assertEquals("HomeWifi", state.availableWifiNetworks.first().ssid)

        viewModel.onWifiPasswordChanged("wifipass123")
        viewModel.onLiteAdminPasscodeChanged("adminpass123")
        viewModel.onLiteAdminPasscodeConfirmChanged("adminpass123")
        viewModel.provisionLiteWifiAndPasscode()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.wifiProvisioningSuccess)
        assertEquals(SetupWizardStep.ACTIVE_CONNECTED, viewModel.uiState.value.wizardStep)
        assertEquals("http://netnest-lite.local:80/api/v1/", appSettingsRepository.storedUrl.value)
        assertEquals("esp32", appSettingsRepository.lastFlavor)
        assertTrue(liteSetupNetworkController.suggestedNetworks.contains("HomeWifi" to "wifipass123"))
        assertFalse(liteSetupNetworkController.joined)
    }

    @Test
    fun `startLiteSetup surfaces an error when the setup access point cannot be joined`() = runTest {
        liteSetupNetworkController.joinResult = Result.failure(IllegalStateException("AP not found"))

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.startLiteSetup()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(SetupWizardStep.PROVISION_LITE_WIFI, state.wizardStep)
        assertFalse(state.isSetupAccessPointJoined)
        assertFalse(state.isJoiningSetupAccessPoint)
        assertNotNull(state.wifiProvisioningError)
    }

    @Test
    fun `provisionLiteWifiAndPasscode is rejected while the setup network is not joined`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onWifiPasswordChanged("wifipass123")
        viewModel.onLiteAdminPasscodeChanged("adminpass123")
        viewModel.onLiteAdminPasscodeConfirmChanged("adminpass123")
        viewModel.provisionLiteWifiAndPasscode()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.wifiProvisioningSuccess)
        assertNotNull(viewModel.uiState.value.wifiProvisioningError)
        assertNull(appSettingsRepository.storedUrl.value)
    }

    @Test
    fun `connectToDiscoveredBox with the setup hotspot routes to PROVISION_LITE_WIFI`() = runTest {
        val candidate = DiscoveredBoxUiModel(
            serviceName = "NetNest Lite",
            hostAddress = "192.168.4.1",
            port = 80,
            baseUrl = "http://192.168.4.1:80/api/v1/",
            isVerified = false,
            model = "NetNest Lite"
        )
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.connectToDiscoveredBox(candidate)
        advanceUntilIdle()

        assertEquals(SetupWizardStep.PROVISION_LITE_WIFI, viewModel.uiState.value.wizardStep)
        assertTrue(liteSetupNetworkController.joined)
        assertNull(appSettingsRepository.storedUrl.value)
    }

    @Test
    fun `provisionLiteWifiAndPasscode with password mismatch shows error and does not transition`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.startLiteSetup()
        advanceUntilIdle()

        viewModel.onWifiPasswordChanged("wifipass123")
        viewModel.onLiteAdminPasscodeChanged("adminpass123")
        viewModel.onLiteAdminPasscodeConfirmChanged("different_passcode")
        viewModel.provisionLiteWifiAndPasscode()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.wifiProvisioningSuccess)
        assertEquals(SetupWizardStep.PROVISION_LITE_WIFI, viewModel.uiState.value.wizardStep)
        assertNotNull(viewModel.uiState.value.wifiProvisioningError)
    }
}

