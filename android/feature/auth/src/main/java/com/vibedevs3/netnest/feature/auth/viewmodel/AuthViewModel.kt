package com.vibedevs3.netnest.feature.auth.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vibedevs3.netnest.core.ui.text.UiText
import com.vibedevs3.netnest.domain.auth.exception.EmailVerificationDispatchException
import com.vibedevs3.netnest.domain.auth.model.ProfileSyncState
import com.vibedevs3.netnest.domain.auth.repository.CloudAuthRepository
import com.vibedevs3.netnest.domain.auth.usecase.SyncUserProfileUseCase
import com.vibedevs3.netnest.feature.auth.R
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class AuthMode {
    SIGN_IN,
    SIGN_UP,
    FORGOT_PASSWORD,
    VERIFY_EMAIL
}

data class AuthUiState(
    val authMode: AuthMode = AuthMode.SIGN_IN,
    val isLoading: Boolean = false,
    val isSuccess: Boolean = false,
    val isNavigateToProfileSetup: Boolean = false,
    val isPasswordResetSent: Boolean = false,
    val isVerificationEmailSent: Boolean = false,
    val isCheckingVerification: Boolean = false,
    val isResendingEmail: Boolean = false,
    val pendingVerificationEmail: String? = null,
    val statusMessage: UiText? = null,
    val profileSyncState: ProfileSyncState = ProfileSyncState.NotStarted,
    val error: UiText? = null
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val cloudAuthRepository: CloudAuthRepository,
    private val syncUserProfileUseCase: SyncUserProfileUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            cloudAuthRepository.currentUser.collect { user ->
                if (user != null && !user.isEmailVerified && user.provider == "password") {
                    _uiState.update { current ->
                        if (current.authMode != AuthMode.VERIFY_EMAIL) {
                            current.copy(
                                authMode = AuthMode.VERIFY_EMAIL,
                                pendingVerificationEmail = user.email,
                                error = null
                            )
                        } else {
                            current.copy(pendingVerificationEmail = user.email)
                        }
                    }
                }
            }
        }
    }

    fun setAuthMode(mode: AuthMode) {
        _uiState.update {
            it.copy(
                authMode = mode,
                error = null,
                statusMessage = null,
                isPasswordResetSent = false,
                isVerificationEmailSent = false,
                isCheckingVerification = false,
                isResendingEmail = false,
                profileSyncState = ProfileSyncState.NotStarted
            )
        }
    }

    fun signInWithEmail(email: String, password: String) {
        if (_uiState.value.isLoading) return

        val trimmedEmail = email.trim()
        val validationError = validateCredentials(
            email = trimmedEmail,
            password = password,
            isSignUp = false
        )
        if (validationError != null) {
            _uiState.update { it.copy(error = validationError) }
            return
        }

        _uiState.update { it.copy(isLoading = true, error = null, statusMessage = null) }
        viewModelScope.launch {
            val result = cloudAuthRepository.signInWithEmail(trimmedEmail, password)
            if (result.isSuccess) {
                val user = result.getOrThrow()
                if (!user.isEmailVerified && user.provider == "password") {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            authMode = AuthMode.VERIFY_EMAIL,
                            pendingVerificationEmail = user.email,
                            isSuccess = false,
                            isNavigateToProfileSetup = false,
                            error = null,
                            statusMessage = null
                        )
                    }
                } else if (user.provider == "password" && user.displayName.isNullOrBlank()) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isNavigateToProfileSetup = true,
                            isSuccess = false,
                            error = null,
                            statusMessage = null
                        )
                    }
                } else {
                    _uiState.update { it.copy(isLoading = false, isSuccess = true) }
                }
            } else {
                val message = result.exceptionOrNull()?.message
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = if (message != null) UiText.DynamicString(message) else UiText.StringResource(R.string.auth_error_default)
                    )
                }
            }
        }
    }

    fun signUpWithEmail(
        email: String,
        password: String,
        confirmPassword: String
    ) {
        if (_uiState.value.isLoading) return

        val trimmedEmail = email.trim()
        val validationError = validateCredentials(
            email = trimmedEmail,
            password = password,
            confirmPassword = confirmPassword,
            isSignUp = true
        )
        if (validationError != null) {
            _uiState.update { it.copy(error = validationError) }
            return
        }

        _uiState.update { it.copy(isLoading = true, error = null, statusMessage = null) }
        viewModelScope.launch {
            val result = cloudAuthRepository.signUpWithEmail(trimmedEmail, password, null)
            if (result.isSuccess) {
                val user = result.getOrThrow()
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        authMode = AuthMode.VERIFY_EMAIL,
                        pendingVerificationEmail = user.email,
                        isVerificationEmailSent = true,
                        isSuccess = false,
                        isNavigateToProfileSetup = false,
                        error = null,
                        statusMessage = null
                    )
                }
            } else {
                val exception = result.exceptionOrNull()
                if (exception is EmailVerificationDispatchException) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            authMode = AuthMode.VERIFY_EMAIL,
                            pendingVerificationEmail = exception.user.email,
                            isVerificationEmailSent = false,
                            isSuccess = false,
                            isNavigateToProfileSetup = false,
                            error = UiText.StringResource(R.string.auth_verify_email_send_failed_retry),
                            statusMessage = null
                        )
                    }
                } else {
                    val message = exception?.message
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = if (message != null) UiText.DynamicString(message) else UiText.StringResource(R.string.auth_error_account_creation_failed)
                        )
                    }
                }
            }
        }
    }

    fun checkEmailVerification() {
        if (_uiState.value.isCheckingVerification || _uiState.value.isLoading) return

        _uiState.update { it.copy(isCheckingVerification = true, error = null, statusMessage = null) }
        viewModelScope.launch {
            val result = cloudAuthRepository.reloadUser()
            if (result.isSuccess) {
                val user = result.getOrThrow()
                if (user.isEmailVerified) {
                    if (user.provider == "password" && user.displayName.isNullOrBlank()) {
                        _uiState.update {
                            it.copy(
                                isCheckingVerification = false,
                                isNavigateToProfileSetup = true,
                                isSuccess = false,
                                error = null
                            )
                        }
                    } else {
                        val syncResult = syncUserProfileUseCase(user, provider = user.provider)
                        val syncState = if (syncResult.isSuccess) {
                            ProfileSyncState.Synced(syncResult.getOrThrow())
                        } else {
                            val err = syncResult.exceptionOrNull() ?: Exception("Failed to sync profile")
                            ProfileSyncState.Failed(err, canRetry = true)
                        }
                        _uiState.update {
                            it.copy(
                                isCheckingVerification = false,
                                isSuccess = true,
                                profileSyncState = syncState
                            )
                        }
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isCheckingVerification = false,
                            error = UiText.StringResource(R.string.auth_verify_email_not_verified)
                        )
                    }
                }
            } else {
                val message = result.exceptionOrNull()?.message
                _uiState.update {
                    it.copy(
                        isCheckingVerification = false,
                        error = if (message != null) UiText.DynamicString(message) else UiText.StringResource(R.string.auth_error_default)
                    )
                }
            }
        }
    }

    fun resendVerificationEmail() {
        if (_uiState.value.isResendingEmail || _uiState.value.isLoading) return

        _uiState.update { it.copy(isResendingEmail = true, error = null, statusMessage = null) }
        viewModelScope.launch {
            val result = cloudAuthRepository.sendEmailVerification()
            if (result.isSuccess) {
                _uiState.update {
                    it.copy(
                        isResendingEmail = false,
                        isVerificationEmailSent = true,
                        statusMessage = UiText.StringResource(R.string.auth_verify_email_resend_success)
                    )
                }
            } else {
                val message = result.exceptionOrNull()?.message
                val errorUiText = when {
                    message?.contains("too many", ignoreCase = true) == true ->
                        UiText.StringResource(R.string.auth_error_too_many_requests)
                    message != null ->
                        UiText.DynamicString(message)
                    else ->
                        UiText.StringResource(R.string.auth_error_default)
                }
                _uiState.update {
                    it.copy(
                        isResendingEmail = false,
                        error = errorUiText
                    )
                }
            }
        }
    }

    fun signOut() {
        if (_uiState.value.isLoading) return

        _uiState.update { it.copy(isLoading = true, error = null, statusMessage = null) }
        viewModelScope.launch {
            cloudAuthRepository.signOut()
            _uiState.value = AuthUiState(authMode = AuthMode.SIGN_IN)
        }
    }

    fun signInWithGoogle(idToken: String) {
        if (_uiState.value.isLoading) return

        if (idToken.isBlank()) {
            _uiState.update { it.copy(error = UiText.StringResource(R.string.auth_error_google_token_empty)) }
            return
        }

        _uiState.update { it.copy(isLoading = true, error = null, statusMessage = null) }
        viewModelScope.launch {
            val result = cloudAuthRepository.signInWithGoogle(idToken)
            if (result.isSuccess) {
                val user = result.getOrThrow()
                val syncResult = syncUserProfileUseCase(user, provider = "google")
                val syncState = if (syncResult.isSuccess) {
                    ProfileSyncState.Synced(syncResult.getOrThrow())
                } else {
                    val err = syncResult.exceptionOrNull() ?: Exception("Failed to sync profile")
                    ProfileSyncState.Failed(err, canRetry = true)
                }
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isSuccess = true,
                        profileSyncState = syncState
                    )
                }
            } else {
                val message = result.exceptionOrNull()?.message
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = if (message != null) UiText.DynamicString(message) else UiText.StringResource(R.string.auth_error_google_failed)
                    )
                }
            }
        }
    }

    fun sendPasswordResetEmail(email: String) {
        if (_uiState.value.isLoading) return

        val trimmedEmail = email.trim()
        if (trimmedEmail.isBlank()) {
            _uiState.update { it.copy(error = UiText.StringResource(R.string.auth_validation_empty_email)) }
            return
        }
        if (!isValidEmailFormat(trimmedEmail)) {
            _uiState.update { it.copy(error = UiText.StringResource(R.string.auth_validation_invalid_email)) }
            return
        }

        _uiState.update { it.copy(isLoading = true, error = null, statusMessage = null) }
        viewModelScope.launch {
            val result = cloudAuthRepository.sendPasswordResetEmail(trimmedEmail)
            if (result.isSuccess) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isPasswordResetSent = true,
                        error = null
                    )
                }
            } else {
                val message = result.exceptionOrNull()?.message
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isPasswordResetSent = false,
                        error = if (message != null) UiText.DynamicString(message) else UiText.StringResource(R.string.auth_error_reset_failed)
                    )
                }
            }
        }
    }

    fun dismissError() {
        _uiState.update { it.copy(error = null) }
    }

    fun dismissStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun setErrorMessage(message: String) {
        _uiState.update { it.copy(isLoading = false, error = UiText.DynamicString(message)) }
    }

    fun setErrorMessage(error: UiText) {
        _uiState.update { it.copy(isLoading = false, error = error) }
    }

    fun resetPasswordResetStatus() {
        _uiState.update { it.copy(isPasswordResetSent = false) }
    }

    fun resetNavigateToProfileSetup() {
        _uiState.update { it.copy(isNavigateToProfileSetup = false) }
    }

    private fun validateCredentials(
        email: String,
        password: String,
        confirmPassword: String? = null,
        isSignUp: Boolean = false
    ): UiText? {
        if (email.isBlank()) {
            return UiText.StringResource(R.string.auth_validation_empty_email)
        }
        if (!isValidEmailFormat(email)) {
            return UiText.StringResource(R.string.auth_validation_invalid_email)
        }
        if (password.isBlank()) {
            return UiText.StringResource(R.string.auth_validation_empty_password)
        }
        if (password.length < 6) {
            return UiText.StringResource(R.string.auth_validation_short_password)
        }
        if (isSignUp && confirmPassword != null && password != confirmPassword) {
            return UiText.StringResource(R.string.auth_validation_password_mismatch)
        }
        return null
    }

    private fun isValidEmailFormat(email: String): Boolean = EMAIL_REGEX.matches(email)

    companion object {
        private val EMAIL_REGEX =
            "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$".toRegex()
    }
}
