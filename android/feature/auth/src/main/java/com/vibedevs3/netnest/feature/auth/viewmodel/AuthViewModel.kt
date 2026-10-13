package com.vibedevs3.netnest.feature.auth.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vibedevs3.netnest.domain.auth.repository.CloudAuthRepository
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
    FORGOT_PASSWORD
}

data class AuthUiState(
    val authMode: AuthMode = AuthMode.SIGN_IN,
    val isLoading: Boolean = false,
    val isSuccess: Boolean = false,
    val isPasswordResetSent: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val cloudAuthRepository: CloudAuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun setAuthMode(mode: AuthMode) {
        _uiState.update {
            it.copy(
                authMode = mode,
                error = null,
                isPasswordResetSent = false
            )
        }
    }

    fun signInWithEmail(email: String, password: String) {
        if (_uiState.value.isLoading) return

        val trimmedEmail = email.trim()
        val validationError = validateCredentials(trimmedEmail, password, isSignUp = false)
        if (validationError != null) {
            _uiState.update { it.copy(error = validationError) }
            return
        }

        _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            val result = cloudAuthRepository.signInWithEmail(trimmedEmail, password)
            if (result.isSuccess) {
                _uiState.update { it.copy(isLoading = false, isSuccess = true) }
            } else {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = result.exceptionOrNull()?.message ?: "Authentication failed."
                    )
                }
            }
        }
    }

    fun signUpWithEmail(email: String, password: String, confirmPassword: String) {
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

        _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            val result = cloudAuthRepository.signUpWithEmail(trimmedEmail, password)
            if (result.isSuccess) {
                _uiState.update { it.copy(isLoading = false, isSuccess = true) }
            } else {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = result.exceptionOrNull()?.message ?: "Account creation failed."
                    )
                }
            }
        }
    }

    fun signInWithGoogle(idToken: String) {
        if (_uiState.value.isLoading) return

        if (idToken.isBlank()) {
            _uiState.update { it.copy(error = "Google Sign-In failed: Token was empty.") }
            return
        }

        _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            val result = cloudAuthRepository.signInWithGoogle(idToken)
            if (result.isSuccess) {
                _uiState.update { it.copy(isLoading = false, isSuccess = true) }
            } else {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = result.exceptionOrNull()?.message ?: "Google Sign-In failed."
                    )
                }
            }
        }
    }

    fun sendPasswordResetEmail(email: String) {
        if (_uiState.value.isLoading) return

        val trimmedEmail = email.trim()
        if (trimmedEmail.isBlank()) {
            _uiState.update { it.copy(error = "Please enter your email address.") }
            return
        }
        if (!isValidEmailFormat(trimmedEmail)) {
            _uiState.update { it.copy(error = "Please enter a valid email address.") }
            return
        }

        _uiState.update { it.copy(isLoading = true, error = null) }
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
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isPasswordResetSent = false,
                        error = result.exceptionOrNull()?.message ?: "Failed to send reset email."
                    )
                }
            }
        }
    }

    fun dismissError() {
        _uiState.update { it.copy(error = null) }
    }

    fun setErrorMessage(message: String) {
        _uiState.update { it.copy(isLoading = false, error = message) }
    }

    fun resetPasswordResetStatus() {
        _uiState.update { it.copy(isPasswordResetSent = false) }
    }

    private fun validateCredentials(
        email: String,
        password: String,
        confirmPassword: String? = null,
        isSignUp: Boolean
    ): String? {
        if (email.isBlank()) {
            return "Please enter your email address."
        }
        if (!isValidEmailFormat(email)) {
            return "Please enter a valid email address."
        }
        if (password.isBlank()) {
            return "Please enter your password."
        }
        if (password.length < 6) {
            return "Password must be at least 6 characters."
        }
        if (isSignUp && confirmPassword != null && password != confirmPassword) {
            return "Passwords do not match."
        }
        return null
    }

    private fun isValidEmailFormat(email: String): Boolean {
        // Standard email regex that does not rely on Android's android.util.Patterns for JVM unit testability
        val emailRegex = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$".toRegex()
        return emailRegex.matches(email)
    }
}
