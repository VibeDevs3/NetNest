package com.vibedevs3.netnest.feature.settings.account

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vibedevs3.netnest.core.ui.text.UiText
import com.vibedevs3.netnest.domain.auth.model.CloudUser
import com.vibedevs3.netnest.domain.auth.model.FamilyRole
import com.vibedevs3.netnest.domain.auth.repository.CloudAuthRepository
import com.vibedevs3.netnest.domain.auth.usecase.GetUserProfileUseCase
import com.vibedevs3.netnest.feature.settings.R
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AccountViewModel @Inject constructor(
    private val cloudAuthRepository: CloudAuthRepository,
    private val getUserProfileUseCase: GetUserProfileUseCase,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val _uiState = MutableStateFlow(AccountUiState(isLoading = true))
    val uiState: StateFlow<AccountUiState> = _uiState.asStateFlow()

    private var currentUser: CloudUser? = null

    init {
        loadUserProfile()
    }

    fun loadUserProfile() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val user = cloudAuthRepository.currentUser.firstOrNull()
            currentUser = user

            if (user == null) {
                _uiState.update { it.copy(isLoading = false) }
                return@launch
            }

            var displayName = user.displayName.orEmpty()
            var avatarUrl = user.avatarUrl
            var resolvedRole: FamilyRole? = null

            try {
                val profileResult = getUserProfileUseCase(user.uid)
                val profile = profileResult.getOrNull()
                if (profile != null) {
                    if (profile.displayName?.isNotBlank() == true) {
                        displayName = profile.displayName.orEmpty()
                    }
                    if (profile.avatarUrl?.isNotBlank() == true) {
                        avatarUrl = profile.avatarUrl
                    }
                    if (profile.role != null) {
                        resolvedRole = FamilyRole.fromStorageKey(profile.role)
                    }
                }
            } catch (_: Exception) {
                // Non-fatal, fallback to Firebase Auth details
            }

            _uiState.update { current ->
                current.copy(
                    fullName = displayName,
                    email = user.email.orEmpty(),
                    selectedRole = resolvedRole,
                    remoteAvatarUrl = avatarUrl,
                    isLoading = false
                )
            }
        }
    }

    fun showSignOutSheet(show: Boolean) {
        _uiState.update { it.copy(showSignOutSheet = show) }
    }

    fun dismissUserMessage() {
        _uiState.update { it.copy(userMessage = null) }
    }

    fun dismissError() {
        _uiState.update { it.copy(error = null) }
    }

    fun signOut() {
        if (_uiState.value.isSigningOut) return

        _uiState.update { it.copy(isSigningOut = true, error = null) }
        viewModelScope.launch {
            try {
                cloudAuthRepository.signOut()
                _uiState.update { it.copy(isSigningOut = false, isSignedOut = true, showSignOutSheet = false) }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isSigningOut = false,
                        error = UiText.StringResource(R.string.account_error_generic)
                    )
                }
            }
        }
    }
}
