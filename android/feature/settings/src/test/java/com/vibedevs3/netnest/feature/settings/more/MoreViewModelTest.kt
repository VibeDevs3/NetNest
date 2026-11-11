package com.vibedevs3.netnest.feature.settings.more

import com.vibedevs3.netnest.domain.auth.model.CloudUser
import com.vibedevs3.netnest.domain.auth.model.UserProfile
import com.vibedevs3.netnest.domain.auth.repository.AppSettingsRepository
import com.vibedevs3.netnest.domain.auth.repository.CloudAuthRepository
import com.vibedevs3.netnest.domain.auth.usecase.GetUserProfileUseCase
import com.vibedevs3.netnest.domain.health.model.BoxSystemInfo
import com.vibedevs3.netnest.domain.health.model.DnsDiagnosticReport
import com.vibedevs3.netnest.domain.health.model.DnsLeakType
import com.vibedevs3.netnest.domain.health.model.DnsShieldStatus
import com.vibedevs3.netnest.domain.health.model.RouterBrand
import com.vibedevs3.netnest.domain.health.usecase.DiagnoseDnsHealthUseCase
import com.vibedevs3.netnest.domain.health.usecase.GetSystemInfoUseCase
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
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MoreViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var cloudAuthRepository: CloudAuthRepository
    private lateinit var getUserProfileUseCase: GetUserProfileUseCase
    private lateinit var appSettingsRepository: AppSettingsRepository
    private lateinit var getSystemInfoUseCase: GetSystemInfoUseCase
    private lateinit var diagnoseDnsHealthUseCase: DiagnoseDnsHealthUseCase

    private val currentUserFlow = MutableStateFlow<CloudUser?>(null)
    private val boxBaseUrlFlow = MutableStateFlow<Result<String?>>(Result.success(null))

    private val testUser = CloudUser(
        uid = "user_99",
        email = "parent@netnest.com",
        displayName = "John Parent",
        avatarUrl = "https://storage.supabase.com/avatar.webp",
        isEmailVerified = true,
        provider = "password"
    )

    private val testProfile = UserProfile(
        id = "user_99",
        email = "parent@netnest.com",
        displayName = "John Parent",
        avatarUrl = "https://storage.supabase.com/avatar.webp",
        role = "father",
        provider = "password"
    )

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        currentUserFlow.value = null
        boxBaseUrlFlow.value = Result.success(null)
        cloudAuthRepository = mockk(relaxed = true) {
            every { currentUser } returns currentUserFlow
        }
        getUserProfileUseCase = mockk()
        appSettingsRepository = mockk(relaxed = true) {
            every { boxBaseUrl } returns boxBaseUrlFlow
        }
        getSystemInfoUseCase = mockk(relaxed = true)
        diagnoseDnsHealthUseCase = mockk(relaxed = true)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loads user info and initials on init`() = runTest {
        currentUserFlow.value = testUser
        coEvery { getUserProfileUseCase("user_99") } returns Result.success(testProfile)

        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals("John Parent", state.displayName)
        assertEquals("parent@netnest.com", state.email)
        assertEquals("https://storage.supabase.com/avatar.webp", state.avatarUrl)
        assertEquals("JP", state.initials)
        assertFalse(state.isBoxPaired)
    }

    @Test
    fun `showSignOutSheet toggles bottom sheet state`() = runTest {
        currentUserFlow.value = testUser
        coEvery { getUserProfileUseCase("user_99") } returns Result.success(testProfile)

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.showSignOutSheet)
        viewModel.showSignOutSheet(true)
        assertTrue(viewModel.uiState.value.showSignOutSheet)
        viewModel.showSignOutSheet(false)
        assertFalse(viewModel.uiState.value.showSignOutSheet)
    }

    @Test
    fun `signOut executes and sets isSignedOut`() = runTest {
        currentUserFlow.value = testUser
        coEvery { getUserProfileUseCase("user_99") } returns Result.success(testProfile)
        coEvery { cloudAuthRepository.signOut() } returns Result.success(Unit)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.signOut()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.isSignedOut)
        assertFalse(state.showSignOutSheet)
        coVerify(exactly = 1) { cloudAuthRepository.signOut() }
    }

    @Test
    fun `loads live box identity when paired`() = runTest {
        currentUserFlow.value = testUser
        coEvery { getUserProfileUseCase("user_99") } returns Result.success(testProfile)
        boxBaseUrlFlow.value = Result.success("http://192.168.0.10:8000")
        coEvery { getSystemInfoUseCase() } returns Result.success(
            BoxSystemInfo(boxName = "Living Room", boxModel = "NetNest One")
        )

        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.isBoxPaired)
        assertEquals("Living Room", state.boxName)
        assertEquals("NetNest One", state.boxModel)
    }

    @Test
    fun `openRouterAssistant shows sheet and loads diagnostic report`() = runTest {
        currentUserFlow.value = testUser
        coEvery { getUserProfileUseCase("user_99") } returns Result.success(testProfile)
        boxBaseUrlFlow.value = Result.success("http://192.168.0.10:8000")
        val report = DnsDiagnosticReport(
            status = DnsShieldStatus.LEAK_DETECTED,
            leakType = DnsLeakType.NETNEST_NOT_CONFIGURED,
            activeDnsServers = listOf("8.8.8.8"),
            expectedBoxIp = "192.168.0.10",
            gatewayIp = "192.168.0.1",
            detectedRouterBrand = RouterBrand.TP_LINK
        )
        coEvery { diagnoseDnsHealthUseCase("http://192.168.0.10:8000") } returns report

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.openRouterAssistant()
        assertTrue(viewModel.uiState.value.showRouterAssistantSheet)
        advanceUntilIdle()

        assertEquals(report, viewModel.uiState.value.dnsDiagnosticReport)
        assertNotNull(viewModel.uiState.value.dnsDiagnosticReport)
        viewModel.dismissRouterAssistant()
        assertFalse(viewModel.uiState.value.showRouterAssistantSheet)
    }

    private fun createViewModel() = MoreViewModel(
        cloudAuthRepository,
        getUserProfileUseCase,
        appSettingsRepository,
        getSystemInfoUseCase,
        diagnoseDnsHealthUseCase
    )
}
