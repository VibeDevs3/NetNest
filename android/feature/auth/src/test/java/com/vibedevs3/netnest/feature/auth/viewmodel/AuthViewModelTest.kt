package com.vibedevs3.netnest.feature.auth.viewmodel

import app.cash.turbine.test
import com.vibedevs3.netnest.core.ui.text.UiText
import com.vibedevs3.netnest.domain.auth.model.CloudUser
import com.vibedevs3.netnest.domain.auth.repository.CloudAuthRepository
import com.vibedevs3.netnest.feature.auth.R
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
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
class AuthViewModelTest {

    private lateinit var viewModel: AuthViewModel
    private val cloudAuthRepository: CloudAuthRepository = mockk(relaxed = true)
    private val testDispatcher = StandardTestDispatcher()

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        coEvery { cloudAuthRepository.currentUser } returns flowOf(null)
        viewModel = AuthViewModel(cloudAuthRepository)
    }

    @AfterEach
    fun teardown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state is default AuthUiState`() {
        val state = viewModel.uiState.value
        assertEquals(AuthMode.SIGN_IN, state.authMode)
        assertFalse(state.isLoading)
        assertFalse(state.isSuccess)
        assertFalse(state.isPasswordResetSent)
        assertNull(state.error)
    }

    @Test
    fun `setAuthMode transitions mode and clears error and reset status`() = runTest {
        viewModel.signInWithEmail("", "pass") // sets error
        assertEquals(
            UiText.StringResource(R.string.auth_validation_empty_email),
            viewModel.uiState.value.error
        )

        viewModel.setAuthMode(AuthMode.SIGN_UP)
        assertEquals(AuthMode.SIGN_UP, viewModel.uiState.value.authMode)
        assertNull(viewModel.uiState.value.error)

        viewModel.setAuthMode(AuthMode.FORGOT_PASSWORD)
        assertEquals(AuthMode.FORGOT_PASSWORD, viewModel.uiState.value.authMode)
    }

    @Test
    fun `signInWithEmail success updates state to isSuccess`() = runTest {
        val user = CloudUser("uid-1", "user@test.com", "Test User")
        coEvery { cloudAuthRepository.signInWithEmail("user@test.com", "password123") } returns Result.success(user)

        viewModel.uiState.test {
            assertEquals(AuthUiState(), awaitItem())

            viewModel.signInWithEmail("user@test.com", "password123")

            assertEquals(AuthUiState(isLoading = true), awaitItem())
            assertEquals(AuthUiState(isLoading = false, isSuccess = true), awaitItem())
        }
    }

    @Test
    fun `signInWithEmail failure updates state with error`() = runTest {
        coEvery { cloudAuthRepository.signInWithEmail("user@test.com", "wrongpass") } returns
                Result.failure(Exception("Invalid credentials"))

        viewModel.uiState.test {
            assertEquals(AuthUiState(), awaitItem())

            viewModel.signInWithEmail("user@test.com", "wrongpass")

            assertEquals(AuthUiState(isLoading = true), awaitItem())
            assertEquals(
                AuthUiState(isLoading = false, error = UiText.DynamicString("Invalid credentials")),
                awaitItem()
            )
        }
    }

    @Test
    fun `signInWithEmail validation checks empty email, invalid email, empty password, short password`() = runTest {
        viewModel.signInWithEmail("", "password123")
        assertEquals(
            UiText.StringResource(R.string.auth_validation_empty_email),
            viewModel.uiState.value.error
        )

        viewModel.signInWithEmail("not-an-email", "password123")
        assertEquals(
            UiText.StringResource(R.string.auth_validation_invalid_email),
            viewModel.uiState.value.error
        )

        viewModel.signInWithEmail("valid@test.com", "")
        assertEquals(
            UiText.StringResource(R.string.auth_validation_empty_password),
            viewModel.uiState.value.error
        )

        viewModel.signInWithEmail("valid@test.com", "12345")
        assertEquals(
            UiText.StringResource(R.string.auth_validation_short_password),
            viewModel.uiState.value.error
        )

        coVerify(exactly = 0) { cloudAuthRepository.signInWithEmail(any(), any()) }
    }

    @Test
    fun `signUpWithEmail success updates state to isSuccess`() = runTest {
        val user = CloudUser("uid-2", "new@test.com", "New User")
        coEvery { cloudAuthRepository.signUpWithEmail("new@test.com", "secure123") } returns Result.success(user)

        viewModel.uiState.test {
            assertEquals(AuthUiState(), awaitItem())

            viewModel.signUpWithEmail("new@test.com", "secure123", "secure123")

            assertEquals(AuthUiState(isLoading = true), awaitItem())
            assertEquals(AuthUiState(isLoading = false, isSuccess = true), awaitItem())
        }
    }

    @Test
    fun `signUpWithEmail failure updates state with error`() = runTest {
        coEvery { cloudAuthRepository.signUpWithEmail("existing@test.com", "secure123") } returns
                Result.failure(Exception("Email already in use"))

        viewModel.uiState.test {
            assertEquals(AuthUiState(), awaitItem())

            viewModel.signUpWithEmail("existing@test.com", "secure123", "secure123")

            assertEquals(AuthUiState(isLoading = true), awaitItem())
            assertEquals(
                AuthUiState(isLoading = false, error = UiText.DynamicString("Email already in use")),
                awaitItem()
            )
        }
    }

    @Test
    fun `signUpWithEmail validation checks password confirmation mismatch`() = runTest {
        viewModel.signUpWithEmail("valid@test.com", "password123", "different123")
        assertEquals(
            UiText.StringResource(R.string.auth_validation_password_mismatch),
            viewModel.uiState.value.error
        )

        coVerify(exactly = 0) { cloudAuthRepository.signUpWithEmail(any(), any()) }
    }

    @Test
    fun `signInWithGoogle success updates state to isSuccess`() = runTest {
        val user = CloudUser("uid-google", "google@test.com", "Google User")
        coEvery { cloudAuthRepository.signInWithGoogle("valid-token") } returns Result.success(user)

        viewModel.uiState.test {
            assertEquals(AuthUiState(), awaitItem())

            viewModel.signInWithGoogle("valid-token")

            assertEquals(AuthUiState(isLoading = true), awaitItem())
            assertEquals(AuthUiState(isLoading = false, isSuccess = true), awaitItem())
        }
    }

    @Test
    fun `signInWithGoogle validation checks empty idToken`() = runTest {
        viewModel.signInWithGoogle("")
        assertEquals(
            UiText.StringResource(R.string.auth_error_google_token_empty),
            viewModel.uiState.value.error
        )
        coVerify(exactly = 0) { cloudAuthRepository.signInWithGoogle(any()) }
    }

    @Test
    fun `signInWithGoogle failure updates state with error`() = runTest {
        coEvery { cloudAuthRepository.signInWithGoogle("bad-token") } returns
                Result.failure(Exception("Google token rejected"))

        viewModel.uiState.test {
            assertEquals(AuthUiState(), awaitItem())

            viewModel.signInWithGoogle("bad-token")

            assertEquals(AuthUiState(isLoading = true), awaitItem())
            assertEquals(
                AuthUiState(isLoading = false, error = UiText.DynamicString("Google token rejected")),
                awaitItem()
            )
        }
    }

    @Test
    fun `sendPasswordResetEmail success updates isPasswordResetSent`() = runTest {
        coEvery { cloudAuthRepository.sendPasswordResetEmail("reset@test.com") } returns Result.success(Unit)

        viewModel.uiState.test {
            assertEquals(AuthUiState(), awaitItem())

            viewModel.sendPasswordResetEmail("reset@test.com")

            assertEquals(AuthUiState(isLoading = true), awaitItem())
            assertEquals(AuthUiState(isLoading = false, isPasswordResetSent = true), awaitItem())
        }
    }

    @Test
    fun `sendPasswordResetEmail failure updates state with error`() = runTest {
        coEvery { cloudAuthRepository.sendPasswordResetEmail("reset@test.com") } returns
                Result.failure(Exception("User not found"))

        viewModel.uiState.test {
            assertEquals(AuthUiState(), awaitItem())

            viewModel.sendPasswordResetEmail("reset@test.com")

            assertEquals(AuthUiState(isLoading = true), awaitItem())
            assertEquals(
                AuthUiState(isLoading = false, error = UiText.DynamicString("User not found")),
                awaitItem()
            )
        }
    }

    @Test
    fun `sendPasswordResetEmail validation checks empty or invalid email`() = runTest {
        viewModel.sendPasswordResetEmail("")
        assertEquals(
            UiText.StringResource(R.string.auth_validation_empty_email),
            viewModel.uiState.value.error
        )

        viewModel.sendPasswordResetEmail("invalid-email")
        assertEquals(
            UiText.StringResource(R.string.auth_validation_invalid_email),
            viewModel.uiState.value.error
        )

        coVerify(exactly = 0) { cloudAuthRepository.sendPasswordResetEmail(any()) }
    }

    @Test
    fun `dismissError and resetPasswordResetStatus clear their respective flags`() = runTest {
        viewModel.signInWithEmail("", "pass")
        assertEquals(
            UiText.StringResource(R.string.auth_validation_empty_email),
            viewModel.uiState.value.error
        )

        viewModel.dismissError()
        assertNull(viewModel.uiState.value.error)

        coEvery { cloudAuthRepository.sendPasswordResetEmail("user@test.com") } returns Result.success(Unit)
        viewModel.sendPasswordResetEmail("user@test.com")
        testScheduler.advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isPasswordResetSent)

        viewModel.resetPasswordResetStatus()
        assertFalse(viewModel.uiState.value.isPasswordResetSent)
    }

    @Test
    fun `setErrorMessage with string and UiText updates error state and clears loading`() {
        viewModel.setErrorMessage("Custom raw error")
        assertEquals(
            UiText.DynamicString("Custom raw error"),
            viewModel.uiState.value.error
        )
        assertFalse(viewModel.uiState.value.isLoading)

        val resError = UiText.StringResource(R.string.auth_error_google_failed)
        viewModel.setErrorMessage(resError)
        assertEquals(resError, viewModel.uiState.value.error)
        assertFalse(viewModel.uiState.value.isLoading)
    }
}

