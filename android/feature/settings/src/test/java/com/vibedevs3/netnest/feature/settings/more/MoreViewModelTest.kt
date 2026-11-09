package com.vibedevs3.netnest.feature.settings.more

import com.vibedevs3.netnest.domain.auth.model.CloudUser
import com.vibedevs3.netnest.domain.auth.model.UserProfile
import com.vibedevs3.netnest.domain.auth.repository.CloudAuthRepository
import com.vibedevs3.netnest.domain.auth.usecase.GetUserProfileUseCase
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
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MoreViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var cloudAuthRepository: CloudAuthRepository
    private lateinit var getUserProfileUseCase: GetUserProfileUseCase

    private val currentUserFlow = MutableStateFlow<CloudUser?>(null)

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
        cloudAuthRepository = mockk(relaxed = true) {
            every { currentUser } returns currentUserFlow
        }
        getUserProfileUseCase = mockk()
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loads user info and initials on init`() = runTest {
        currentUserFlow.value = testUser
        coEvery { getUserProfileUseCase("user_99") } returns Result.success(testProfile)

        val viewModel = MoreViewModel(cloudAuthRepository, getUserProfileUseCase)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals("John Parent", state.displayName)
        assertEquals("parent@netnest.com", state.email)
        assertEquals("https://storage.supabase.com/avatar.webp", state.avatarUrl)
        assertEquals("JP", state.initials)
    }

    @Test
    fun `showSignOutSheet toggles bottom sheet state`() = runTest {
        currentUserFlow.value = testUser
        coEvery { getUserProfileUseCase("user_99") } returns Result.success(testProfile)

        val viewModel = MoreViewModel(cloudAuthRepository, getUserProfileUseCase)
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

        val viewModel = MoreViewModel(cloudAuthRepository, getUserProfileUseCase)
        advanceUntilIdle()

        viewModel.signOut()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.isSignedOut)
        assertFalse(state.showSignOutSheet)
        coVerify(exactly = 1) { cloudAuthRepository.signOut() }
    }
}
