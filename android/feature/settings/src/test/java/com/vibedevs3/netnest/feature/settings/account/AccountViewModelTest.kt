package com.vibedevs3.netnest.feature.settings.account

import androidx.lifecycle.SavedStateHandle
import com.vibedevs3.netnest.core.ui.text.UiText
import com.vibedevs3.netnest.domain.auth.model.CloudUser
import com.vibedevs3.netnest.domain.auth.model.FamilyRole
import com.vibedevs3.netnest.domain.auth.model.UserProfile
import com.vibedevs3.netnest.domain.auth.repository.CloudAuthRepository
import com.vibedevs3.netnest.domain.auth.usecase.GetUserProfileUseCase
import com.vibedevs3.netnest.feature.settings.R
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
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AccountViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var cloudAuthRepository: CloudAuthRepository
    private lateinit var getUserProfileUseCase: GetUserProfileUseCase
    private lateinit var savedStateHandle: SavedStateHandle

    private val currentUserFlow = MutableStateFlow<CloudUser?>(null)

    private val testUser = CloudUser(
        uid = "user_42",
        email = "parent@netnest.com",
        displayName = "Jane Doe",
        avatarUrl = "https://storage.supabase.com/avatars/jane.webp",
        isEmailVerified = true,
        provider = "password"
    )

    private val testProfile = UserProfile(
        id = "user_42",
        email = "parent@netnest.com",
        displayName = "Jane Doe",
        avatarUrl = "https://storage.supabase.com/avatars/jane.webp",
        role = "mother",
        provider = "password"
    )

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)

        cloudAuthRepository = mockk(relaxed = true) {
            every { currentUser } returns currentUserFlow
        }
        getUserProfileUseCase = mockk()
        savedStateHandle = SavedStateHandle()
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(): AccountViewModel {
        return AccountViewModel(
            cloudAuthRepository = cloudAuthRepository,
            getUserProfileUseCase = getUserProfileUseCase,
            savedStateHandle = savedStateHandle
        )
    }

    @Test
    fun `initial state loads profile from usecase and repository`() = runTest(testDispatcher) {
        currentUserFlow.value = testUser
        coEvery { getUserProfileUseCase("user_42") } returns Result.success(testProfile)

        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("Jane Doe", state.fullName)
        assertEquals("parent@netnest.com", state.email)
        assertEquals(FamilyRole.MOTHER, state.selectedRole)
        assertEquals("https://storage.supabase.com/avatars/jane.webp", state.remoteAvatarUrl)
        assertEquals("JD", state.initials)
        assertFalse(state.isLoading)
        assertNull(state.error)
    }

    @Test
    fun `initial state falls back to CloudUser if profile usecase returns null or error`() = runTest(testDispatcher) {
        currentUserFlow.value = testUser
        coEvery { getUserProfileUseCase("user_42") } returns Result.failure(RuntimeException("Supabase offline"))

        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("Jane Doe", state.fullName)
        assertEquals("parent@netnest.com", state.email)
        assertNull(state.selectedRole)
        assertEquals("https://storage.supabase.com/avatars/jane.webp", state.remoteAvatarUrl)
        assertFalse(state.isLoading)
    }

    @Test
    fun `showSignOutSheet updates sheet visibility flag`() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.showSignOutSheet)

        viewModel.showSignOutSheet(true)
        assertTrue(viewModel.uiState.value.showSignOutSheet)

        viewModel.showSignOutSheet(false)
        assertFalse(viewModel.uiState.value.showSignOutSheet)
    }

    @Test
    fun `signOut delegates to cloudAuthRepository and updates isSignedOut`() = runTest(testDispatcher) {
        currentUserFlow.value = testUser
        coEvery { getUserProfileUseCase("user_42") } returns Result.success(testProfile)
        coEvery { cloudAuthRepository.signOut() } returns Result.success(Unit)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.showSignOutSheet(true)
        viewModel.signOut()
        advanceUntilIdle()

        coVerify(exactly = 1) { cloudAuthRepository.signOut() }
        val state = viewModel.uiState.value
        assertTrue(state.isSignedOut)
        assertFalse(state.isSigningOut)
        assertFalse(state.showSignOutSheet)
    }

    @Test
    fun `signOut failure updates error and resets isSigningOut`() = runTest(testDispatcher) {
        currentUserFlow.value = testUser
        coEvery { getUserProfileUseCase("user_42") } returns Result.success(testProfile)
        coEvery { cloudAuthRepository.signOut() } throws RuntimeException("Network error")

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.signOut()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isSignedOut)
        assertFalse(state.isSigningOut)
        assertEquals(UiText.StringResource(R.string.account_error_generic), state.error)
    }

    @Test
    fun `dismissUserMessage and dismissError clear corresponding state properties`() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.dismissError()
        viewModel.dismissUserMessage()

        assertNull(viewModel.uiState.value.error)
        assertNull(viewModel.uiState.value.userMessage)
    }
}
