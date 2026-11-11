package com.vibedevs3.netnest.feature.settings.boxprofile

import app.cash.turbine.test
import com.vibedevs3.netnest.domain.auth.repository.AppSettingsRepository
import com.vibedevs3.netnest.domain.auth.usecase.ChangeLocalAdminPasswordUseCase
import com.vibedevs3.netnest.domain.auth.usecase.LogoutLocalAdminUseCase
import com.vibedevs3.netnest.domain.health.model.BoxHealth
import com.vibedevs3.netnest.domain.health.model.BoxSystemInfo
import com.vibedevs3.netnest.domain.health.usecase.FactoryResetBoxUseCase
import com.vibedevs3.netnest.domain.health.usecase.GetFilteringStatusUseCase
import com.vibedevs3.netnest.domain.health.usecase.GetSystemInfoUseCase
import com.vibedevs3.netnest.domain.health.usecase.ProbeBoxHealthUseCase
import com.vibedevs3.netnest.domain.health.usecase.SetFilteringStatusUseCase
import io.mockk.coEvery
import io.mockk.coVerify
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
class BoxProfileViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var appSettingsRepository: AppSettingsRepository
    private lateinit var probeBoxHealthUseCase: ProbeBoxHealthUseCase
    private lateinit var getSystemInfoUseCase: GetSystemInfoUseCase
    private lateinit var getFilteringStatusUseCase: GetFilteringStatusUseCase
    private lateinit var setFilteringStatusUseCase: SetFilteringStatusUseCase
    private lateinit var changeLocalAdminPasswordUseCase: ChangeLocalAdminPasswordUseCase
    private lateinit var logoutLocalAdminUseCase: LogoutLocalAdminUseCase
    private lateinit var factoryResetBoxUseCase: FactoryResetBoxUseCase

    private val boxBaseUrlFlow = MutableStateFlow<Result<String?>>(Result.success(null))

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        appSettingsRepository = mockk(relaxed = true) {
            every { boxBaseUrl } returns boxBaseUrlFlow
        }
        probeBoxHealthUseCase = mockk()
        getSystemInfoUseCase = mockk()
        coEvery { getSystemInfoUseCase() } returns Result.success(
            BoxSystemInfo(
                boxName = "NetNest One",
                lanIp = "192.168.1.100",
                dnsPort = 53,
                boxModel = "NetNest One",
                firmwareVersion = "1.0.0"
            )
        )
        getFilteringStatusUseCase = mockk()
        setFilteringStatusUseCase = mockk()
        changeLocalAdminPasswordUseCase = mockk()
        logoutLocalAdminUseCase = mockk(relaxed = true)
        factoryResetBoxUseCase = mockk()
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(): BoxProfileViewModel {
        return BoxProfileViewModel(
            appSettingsRepository = appSettingsRepository,
            probeBoxHealthUseCase = probeBoxHealthUseCase,
            getSystemInfoUseCase = getSystemInfoUseCase,
            getFilteringStatusUseCase = getFilteringStatusUseCase,
            setFilteringStatusUseCase = setFilteringStatusUseCase,
            changeLocalAdminPasswordUseCase = changeLocalAdminPasswordUseCase,
            logoutLocalAdminUseCase = logoutLocalAdminUseCase,
            factoryResetBoxUseCase = factoryResetBoxUseCase
        )
    }

    @Test
    fun `initial state when no box connected sets isBoxConnected false and isLoading false`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertFalse(state.isBoxConnected)
            assertFalse(state.isLoading)
            assertNull(state.health)
            assertNull(state.boxBaseUrl)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `when box connected and probe succeeds, loads health and sets isFilteringEnabled`() = runTest {
        val fakeHealth = BoxHealth(
            status = "healthy",
            api = "healthy",
            database = "healthy",
            dnsEngine = "running",
            activitySync = "healthy",
            filteringEnabled = true
        )
        coEvery { probeBoxHealthUseCase("http://192.168.1.100:8000") } returns Result.success(fakeHealth)
        boxBaseUrlFlow.value = Result.success("http://192.168.1.100:8000")

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertTrue(state.isBoxConnected)
            assertFalse(state.isLoading)
            assertNotNull(state.health)
            assertTrue(state.isFilteringEnabled)
            assertEquals("NetNest One", state.boxName)
            assertEquals("NetNest One", state.boxModel)
            assertEquals("1.0.0", state.firmwareVersion)
            assertEquals("192.168.1.100", state.lanIp)
            assertEquals(53, state.dnsPort)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `when system info missing lan ip, profile uses host only not api url`() = runTest {
        val fakeHealth = BoxHealth(
            status = "healthy",
            api = "healthy",
            database = "healthy",
            dnsEngine = "running",
            activitySync = "healthy",
            filteringEnabled = true
        )
        coEvery { probeBoxHealthUseCase("http://192.168.1.100:8000/api/v1/") } returns Result.success(fakeHealth)
        coEvery { getSystemInfoUseCase() } returns Result.success(
            BoxSystemInfo(boxName = "NetNest One", lanIp = null, boxModel = "NetNest One")
        )
        boxBaseUrlFlow.value = Result.success("http://192.168.1.100:8000/api/v1/")

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertEquals("192.168.1.100", state.lanIp)
            assertFalse(state.lanIp.orEmpty().contains(":8000"))
            assertFalse(state.lanIp.orEmpty().contains("api/v1"))
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `when probe fails, sets errorMessage and keeps isBoxConnected true`() = runTest {
        coEvery { probeBoxHealthUseCase("http://192.168.1.100:8000") } returns Result.failure(Exception("Connection timeout"))
        boxBaseUrlFlow.value = Result.success("http://192.168.1.100:8000")

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertTrue(state.isBoxConnected)
            assertFalse(state.isLoading)
            assertNotNull(state.errorMessage)
            assertTrue(state.errorMessage!!.contains("timeout"))
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `toggleGlobalFiltering success updates isFilteringEnabled and triggers health probe`() = runTest {
        val fakeHealthEnabled = BoxHealth(
            status = "healthy",
            api = "healthy",
            database = "healthy",
            dnsEngine = "running",
            activitySync = "healthy",
            filteringEnabled = true
        )
        val fakeHealthDisabled = fakeHealthEnabled.copy(filteringEnabled = false)
        coEvery { probeBoxHealthUseCase(any()) } returns Result.success(fakeHealthEnabled) andThen Result.success(fakeHealthDisabled)
        coEvery { setFilteringStatusUseCase(false) } returns Result.success(false)
        boxBaseUrlFlow.value = Result.success("http://192.168.1.100:8000")

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.toggleGlobalFiltering(false)
        advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertFalse(state.isFilteringEnabled)
            assertFalse(state.isTogglingFiltering)
            cancelAndIgnoreRemainingEvents()
        }
        coVerify { setFilteringStatusUseCase(false) }
    }

    @Test
    fun `toggleGlobalFiltering failure preserves filtering status and sets errorMessage`() = runTest {
        val fakeHealth = BoxHealth(
            status = "healthy",
            api = "healthy",
            database = "healthy",
            dnsEngine = "running",
            activitySync = "healthy",
            filteringEnabled = true
        )
        coEvery { probeBoxHealthUseCase(any()) } returns Result.success(fakeHealth)
        coEvery { setFilteringStatusUseCase(false) } returns Result.failure(Exception("Network unreachable"))
        boxBaseUrlFlow.value = Result.success("http://192.168.1.100:8000")

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.toggleGlobalFiltering(false)
        advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertTrue(state.isFilteringEnabled) // unchanged
            assertFalse(state.isTogglingFiltering)
            assertEquals("Network unreachable", state.errorMessage)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `changePasscode rejects blank current password`() = runTest {
        val viewModel = createViewModel()
        viewModel.changePasscode("", "newpassword123", "newpassword123", "Success")

        assertEquals("Current passcode is required", viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `changePasscode rejects new password shorter than 8 characters`() = runTest {
        val viewModel = createViewModel()
        viewModel.changePasscode("current123", "short", "short", "Success")

        assertEquals("New passcode must be at least 8 characters", viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `changePasscode rejects mismatched confirmation password`() = runTest {
        val viewModel = createViewModel()
        viewModel.changePasscode("current123", "newpassword123", "different123", "Success")

        assertEquals("New passcodes do not match", viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `changePasscode success updates userMessage and closes dialog`() = runTest {
        coEvery { changeLocalAdminPasswordUseCase("oldpass123", "newpass123") } returns Result.success(Unit)
        val viewModel = createViewModel()
        viewModel.openChangePasscodeDialog()

        viewModel.changePasscode("oldpass123", "newpass123", "newpass123", "Passcode updated successfully")
        advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertFalse(state.isChangePasscodeDialogOpen)
            assertFalse(state.isChangingPasscode)
            assertEquals("Passcode updated successfully", state.userMessage)
            assertNull(state.errorMessage)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `changePasscode failure sets errorMessage and keeps dialog open`() = runTest {
        coEvery { changeLocalAdminPasswordUseCase("wrongpass", "newpass123") } returns Result.failure(Exception("Invalid current password"))
        val viewModel = createViewModel()
        viewModel.openChangePasscodeDialog()

        viewModel.changePasscode("wrongpass", "newpass123", "newpass123", "Passcode updated")
        advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertTrue(state.isChangePasscodeDialogOpen)
            assertFalse(state.isChangingPasscode)
            assertEquals("Invalid current password", state.errorMessage)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `disconnectSession logs out and flags sessionTerminated`() = runTest {
        coEvery { logoutLocalAdminUseCase() } returns Result.success(Unit)
        val viewModel = createViewModel()

        viewModel.disconnectSession()
        advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertFalse(state.isDisconnecting)
            assertTrue(state.sessionTerminated)
            cancelAndIgnoreRemainingEvents()
        }
        coVerify { logoutLocalAdminUseCase() }
    }

    @Test
    fun `unpairBox logs out, clears box base URL, and flags sessionTerminated`() = runTest {
        coEvery { logoutLocalAdminUseCase() } returns Result.success(Unit)
        coEvery { appSettingsRepository.clearBoxBaseUrl() } returns Result.success(Unit)
        val viewModel = createViewModel()
        viewModel.openUnpairDialog()

        viewModel.unpairBox()
        advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertFalse(state.isUnpairing)
            assertFalse(state.isUnpairDialogOpen)
            assertFalse(state.isBoxConnected)
            assertTrue(state.sessionTerminated)
            cancelAndIgnoreRemainingEvents()
        }
        coVerify { logoutLocalAdminUseCase() }
        coVerify { appSettingsRepository.clearBoxBaseUrl() }
    }

    @Test
    fun `openFactoryResetDialog and dismissFactoryResetDialog toggle dialog state`() = runTest {
        val viewModel = createViewModel()

        viewModel.openFactoryResetDialog()
        assertTrue(viewModel.uiState.value.isFactoryResetDialogOpen)

        viewModel.dismissFactoryResetDialog()
        assertFalse(viewModel.uiState.value.isFactoryResetDialogOpen)
        assertFalse(viewModel.uiState.value.isFactoryResetting)
    }

    @Test
    fun `factoryResetBox success wipes box, clears baseUrl, logs out and flags sessionTerminated`() = runTest {
        coEvery { factoryResetBoxUseCase() } returns Result.success(Unit)
        coEvery { logoutLocalAdminUseCase() } returns Result.success(Unit)
        coEvery { appSettingsRepository.clearBoxBaseUrl() } returns Result.success(Unit)

        val viewModel = createViewModel()
        viewModel.openFactoryResetDialog()

        viewModel.factoryResetBox()
        advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertFalse(state.isFactoryResetting)
            assertFalse(state.isFactoryResetDialogOpen)
            assertFalse(state.isBoxConnected)
            assertTrue(state.sessionTerminated)
            cancelAndIgnoreRemainingEvents()
        }

        coVerify { factoryResetBoxUseCase() }
        coVerify { logoutLocalAdminUseCase() }
        coVerify { appSettingsRepository.clearBoxBaseUrl() }
    }

    @Test
    fun `factoryResetBox failure sets errorMessage and retains session`() = runTest {
        coEvery { factoryResetBoxUseCase() } returns Result.failure(Exception("Hardware wipe timeout"))

        val viewModel = createViewModel()
        viewModel.openFactoryResetDialog()

        viewModel.factoryResetBox()
        advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertFalse(state.isFactoryResetting)
            assertFalse(state.isFactoryResetDialogOpen)
            assertFalse(state.sessionTerminated)
            assertEquals("Hardware wipe timeout", state.errorMessage)
            cancelAndIgnoreRemainingEvents()
        }

        coVerify { factoryResetBoxUseCase() }
        coVerify(exactly = 0) { logoutLocalAdminUseCase() }
        coVerify(exactly = 0) { appSettingsRepository.clearBoxBaseUrl() }
    }
}
