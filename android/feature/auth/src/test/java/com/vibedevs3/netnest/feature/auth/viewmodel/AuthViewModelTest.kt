package com.vibedevs3.netnest.feature.auth.viewmodel

import app.cash.turbine.test
import com.vibedevs3.netnest.core.ui.text.UiText
import com.vibedevs3.netnest.domain.auth.exception.EmailVerificationDispatchException
import com.vibedevs3.netnest.domain.auth.model.CloudUser
import com.vibedevs3.netnest.domain.auth.model.ProfileSyncState
import com.vibedevs3.netnest.domain.auth.model.UserProfile
import com.vibedevs3.netnest.domain.auth.repository.CloudAuthRepository
import com.vibedevs3.netnest.domain.auth.usecase.SyncUserProfileUseCase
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
    private val syncUserProfileUseCase: SyncUserProfileUseCase = mockk(relaxed = true)
    private val testDispatcher = StandardTestDispatcher()

    private val testProfile = UserProfile(
        id = "test-uid",
        email = "user@test.com",
        displayName = "Test User",
        avatarUrl = null,
        provider = "password",
        createdAt = "2026-10-13T00:00:00Z",
        updatedAt = "2026-10-13T00:00:00Z"
    )

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        coEvery { cloudAuthRepository.currentUser } returns flowOf(null)
        coEvery { syncUserProfileUseCase(any(), any(), any()) } returns Result.success(testProfile)
        viewModel = AuthViewModel(
            cloudAuthRepository = cloudAuthRepository,
            syncUserProfileUseCase = syncUserProfileUseCase
        )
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
        assertFalse(state.isNavigateToProfileSetup)
        assertFalse(state.isPasswordResetSent)
        assertFalse(state.isVerificationEmailSent)
        assertFalse(state.isCheckingVerification)
        assertFalse(state.isResendingEmail)
        assertNull(state.pendingVerificationEmail)
        assertNull(state.statusMessage)
        assertEquals(ProfileSyncState.NotStarted, state.profileSyncState)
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
        assertEquals(ProfileSyncState.NotStarted, viewModel.uiState.value.profileSyncState)

        viewModel.setAuthMode(AuthMode.FORGOT_PASSWORD)
        assertEquals(AuthMode.FORGOT_PASSWORD, viewModel.uiState.value.authMode)
    }

    @Test
    fun `signInWithEmail success when displayName is present updates state to isSuccess`() = runTest {
        val user = CloudUser("uid-1", "user@test.com", "Test User", isEmailVerified = true, provider = "password")
        coEvery { cloudAuthRepository.signInWithEmail("user@test.com", "password123") } returns Result.success(user)

        viewModel.uiState.test {
            assertEquals(AuthUiState(), awaitItem())

            viewModel.signInWithEmail("user@test.com", "password123")

            assertEquals(AuthUiState(isLoading = true), awaitItem())
            assertEquals(
                AuthUiState(isLoading = false, isSuccess = true, profileSyncState = ProfileSyncState.NotStarted),
                awaitItem()
            )
        }

        coVerify(exactly = 0) { syncUserProfileUseCase(any(), any()) }
    }

    @Test
    fun `signInWithEmail success when verified and displayName is blank sets isNavigateToProfileSetup true`() = runTest {
        val user = CloudUser("uid-1", "user@test.com", null, isEmailVerified = true, provider = "password")
        coEvery { cloudAuthRepository.signInWithEmail("user@test.com", "password123") } returns Result.success(user)

        viewModel.uiState.test {
            assertEquals(AuthUiState(), awaitItem())

            viewModel.signInWithEmail("user@test.com", "password123")

            assertEquals(AuthUiState(isLoading = true), awaitItem())
            val state = awaitItem()
            assertFalse(state.isLoading)
            assertFalse(state.isSuccess)
            assertTrue(state.isNavigateToProfileSetup)
        }

        coVerify(exactly = 0) { syncUserProfileUseCase(any(), any()) }
    }

    @Test
    fun `signInWithEmail when unverified transitions to VERIFY_EMAIL with pendingVerificationEmail`() = runTest {
        val user = CloudUser("uid-1", "user@test.com", "Test User", isEmailVerified = false, provider = "password")
        coEvery { cloudAuthRepository.signInWithEmail("user@test.com", "password123") } returns Result.success(user)

        viewModel.uiState.test {
            assertEquals(AuthUiState(), awaitItem())

            viewModel.signInWithEmail("user@test.com", "password123")

            assertEquals(AuthUiState(isLoading = true), awaitItem())
            val state = awaitItem()
            assertFalse(state.isLoading)
            assertFalse(state.isSuccess)
            assertEquals(AuthMode.VERIFY_EMAIL, state.authMode)
            assertEquals("user@test.com", state.pendingVerificationEmail)
        }

        coVerify(exactly = 0) { syncUserProfileUseCase(any(), any()) }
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
    fun `signUpWithEmail success transitions to VERIFY_EMAIL without immediate profile sync`() = runTest {
        val user = CloudUser("uid-2", "new@test.com", null, isEmailVerified = false, provider = "password")
        coEvery { cloudAuthRepository.signUpWithEmail("new@test.com", "secure123", null) } returns Result.success(user)

        viewModel.uiState.test {
            assertEquals(AuthUiState(), awaitItem())

            viewModel.signUpWithEmail("new@test.com", "secure123", "secure123")

            assertEquals(AuthUiState(isLoading = true), awaitItem())
            val state = awaitItem()
            assertFalse(state.isLoading)
            assertFalse(state.isSuccess)
            assertEquals(AuthMode.VERIFY_EMAIL, state.authMode)
            assertEquals("new@test.com", state.pendingVerificationEmail)
            assertTrue(state.isVerificationEmailSent)
            assertNull(state.error)
        }

        coVerify(exactly = 0) { syncUserProfileUseCase(any(), any(), any()) }
    }

    @Test
    fun `signUpWithEmail when dispatch fails transitions to VERIFY_EMAIL with retry error`() = runTest {
        val user = CloudUser("uid-2", "new@test.com", null, isEmailVerified = false, provider = "password")
        coEvery { cloudAuthRepository.signUpWithEmail("new@test.com", "secure123", null) } returns
                Result.failure(EmailVerificationDispatchException(user, Exception("Network error")))

        viewModel.uiState.test {
            assertEquals(AuthUiState(), awaitItem())

            viewModel.signUpWithEmail("new@test.com", "secure123", "secure123")

            assertEquals(AuthUiState(isLoading = true), awaitItem())
            val state = awaitItem()
            assertFalse(state.isLoading)
            assertFalse(state.isSuccess)
            assertEquals(AuthMode.VERIFY_EMAIL, state.authMode)
            assertEquals("new@test.com", state.pendingVerificationEmail)
            assertFalse(state.isVerificationEmailSent)
            assertEquals(
                UiText.StringResource(R.string.auth_verify_email_send_failed_retry),
                state.error
            )
        }

        coVerify(exactly = 0) { syncUserProfileUseCase(any(), any(), any()) }
    }

    @Test
    fun `checkEmailVerification when verified and displayName is blank sets isNavigateToProfileSetup true without sync`() = runTest {
        val user = CloudUser("uid-2", "new@test.com", null, isEmailVerified = true, provider = "password")
        coEvery { cloudAuthRepository.reloadUser() } returns Result.success(user)

        viewModel.setAuthMode(AuthMode.VERIFY_EMAIL)

        viewModel.checkEmailVerification()
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isCheckingVerification)
        assertFalse(state.isSuccess)
        assertTrue(state.isNavigateToProfileSetup)
        assertEquals(ProfileSyncState.NotStarted, state.profileSyncState)
        coVerify(exactly = 0) { syncUserProfileUseCase(any(), any(), any()) }
    }

    @Test
    fun `checkEmailVerification when verified and displayName is present triggers sync and updates state to isSuccess`() = runTest {
        val user = CloudUser("uid-2", "new@test.com", "Existing Name", isEmailVerified = true, provider = "password")
        val expectedProfile = testProfile.copy(id = "uid-2", email = "new@test.com", displayName = "Existing Name", provider = "password")
        coEvery { cloudAuthRepository.reloadUser() } returns Result.success(user)
        coEvery { syncUserProfileUseCase(user, "password", null) } returns Result.success(expectedProfile)

        viewModel.setAuthMode(AuthMode.VERIFY_EMAIL)

        viewModel.checkEmailVerification()
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isCheckingVerification)
        assertTrue(state.isSuccess)
        assertFalse(state.isNavigateToProfileSetup)
        assertEquals(ProfileSyncState.Synced(expectedProfile), state.profileSyncState)
        coVerify(exactly = 1) { syncUserProfileUseCase(user, "password", null) }
    }

    @Test
    fun `checkEmailVerification when still unverified updates error without sync`() = runTest {
        val user = CloudUser("uid-2", "new@test.com", "New User", isEmailVerified = false, provider = "password")
        coEvery { cloudAuthRepository.reloadUser() } returns Result.success(user)

        viewModel.setAuthMode(AuthMode.VERIFY_EMAIL)

        viewModel.checkEmailVerification()
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isCheckingVerification)
        assertFalse(state.isSuccess)
        assertEquals(UiText.StringResource(R.string.auth_verify_email_not_verified), state.error)
        coVerify(exactly = 0) { syncUserProfileUseCase(any(), any()) }
    }

    @Test
    fun `checkEmailVerification when reload fails updates error`() = runTest {
        coEvery { cloudAuthRepository.reloadUser() } returns Result.failure(Exception("Network timeout"))

        viewModel.setAuthMode(AuthMode.VERIFY_EMAIL)

        viewModel.checkEmailVerification()
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isCheckingVerification)
        assertFalse(state.isSuccess)
        assertEquals(UiText.DynamicString("Network timeout"), state.error)
    }

    @Test
    fun `resendVerificationEmail success updates statusMessage and sets isVerificationEmailSent`() = runTest {
        coEvery { cloudAuthRepository.sendEmailVerification() } returns Result.success(Unit)

        viewModel.resendVerificationEmail()
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isResendingEmail)
        assertTrue(state.isVerificationEmailSent)
        assertEquals(UiText.StringResource(R.string.auth_verify_email_resend_success), state.statusMessage)
    }

    @Test
    fun `resendVerificationEmail rate limited sets too many requests error`() = runTest {
        coEvery { cloudAuthRepository.sendEmailVerification() } returns Result.failure(Exception("Too many requests"))

        viewModel.resendVerificationEmail()
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isResendingEmail)
        assertEquals(UiText.StringResource(R.string.auth_error_too_many_requests), state.error)
    }

    @Test
    fun `signOut calls repository signOut and resets to SIGN_IN`() = runTest {
        coEvery { cloudAuthRepository.signOut() } returns Result.success(Unit)

        viewModel.setAuthMode(AuthMode.VERIFY_EMAIL)
        viewModel.signOut()
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(AuthMode.SIGN_IN, state.authMode)
        assertNull(state.pendingVerificationEmail)
        coVerify(exactly = 1) { cloudAuthRepository.signOut() }
    }

    @Test
    fun `signUpWithEmail failure updates state with error and does not sync profile`() = runTest {
        coEvery { cloudAuthRepository.signUpWithEmail("existing@test.com", "secure123", null) } returns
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

        coVerify(exactly = 0) { syncUserProfileUseCase(any(), any(), any()) }
    }

    @Test
    fun `signUpWithEmail validation checks password confirmation mismatch`() = runTest {
        viewModel.signUpWithEmail("valid@test.com", "password123", "different123")
        assertEquals(
            UiText.StringResource(R.string.auth_validation_password_mismatch),
            viewModel.uiState.value.error
        )

        coVerify(exactly = 0) { cloudAuthRepository.signUpWithEmail(any(), any(), any()) }
    }

    @Test
    fun `signInWithGoogle success triggers sync and updates state to isSuccess with Synced profile`() = runTest {
        val user = CloudUser("uid-google", "google@test.com", "Google User")
        val googleProfile = testProfile.copy(id = "uid-google", email = "google@test.com", provider = "google")
        coEvery { cloudAuthRepository.signInWithGoogle("valid-token") } returns Result.success(user)
        coEvery { syncUserProfileUseCase(user, "google") } returns Result.success(googleProfile)

        viewModel.uiState.test {
            assertEquals(AuthUiState(), awaitItem())

            viewModel.signInWithGoogle("valid-token")

            assertEquals(AuthUiState(isLoading = true), awaitItem())
            assertEquals(
                AuthUiState(
                    isLoading = false,
                    isSuccess = true,
                    profileSyncState = ProfileSyncState.Synced(googleProfile)
                ),
                awaitItem()
            )
        }

        coVerify(exactly = 1) { syncUserProfileUseCase(user, "google") }
    }

    @Test
    fun `signInWithGoogle when sync fails still marks isSuccess true with honest ProfileSyncState Failed`() = runTest {
        val user = CloudUser("uid-google", "google@test.com", "Google User")
        val syncException = RuntimeException("Network timeout")
        coEvery { cloudAuthRepository.signInWithGoogle("valid-token") } returns Result.success(user)
        coEvery { syncUserProfileUseCase(user, "google") } returns Result.failure(syncException)

        viewModel.uiState.test {
            assertEquals(AuthUiState(), awaitItem())

            viewModel.signInWithGoogle("valid-token")

            assertEquals(AuthUiState(isLoading = true), awaitItem())
            val finalState = awaitItem()
            assertTrue(finalState.isSuccess)
            assertFalse(finalState.isLoading)
            val syncState = finalState.profileSyncState
            assertTrue(syncState is ProfileSyncState.Failed)
            val failed = syncState as ProfileSyncState.Failed
            assertEquals("Network timeout", failed.error.message)
            assertTrue(failed.canRetry)
        }

        coVerify(exactly = 1) { syncUserProfileUseCase(user, "google") }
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
    fun `resetNavigateToProfileSetup resets the isNavigateToProfileSetup flag`() = runTest {
        val user = CloudUser("uid-1", "user@test.com", null, isEmailVerified = true, provider = "password")
        coEvery { cloudAuthRepository.signInWithEmail("user@test.com", "password123") } returns Result.success(user)

        viewModel.signInWithEmail("user@test.com", "password123")
        testScheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isNavigateToProfileSetup)

        viewModel.resetNavigateToProfileSetup()
        assertFalse(viewModel.uiState.value.isNavigateToProfileSetup)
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
