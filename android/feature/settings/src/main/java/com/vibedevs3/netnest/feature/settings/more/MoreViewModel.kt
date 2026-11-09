package com.vibedevs3.netnest.feature.settings.more

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vibedevs3.netnest.domain.auth.repository.CloudAuthRepository
import com.vibedevs3.netnest.domain.auth.usecase.GetUserProfileUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MoreViewModel @Inject constructor(
    private val cloudAuthRepository: CloudAuthRepository,
    private val getUserProfileUseCase: GetUserProfileUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(MoreUiState(isLoading = true))
    val uiState: StateFlow<MoreUiState> = _uiState.asStateFlow()

    init {
        observeCurrentUser()
    }

    private fun observeCurrentUser() {
        viewModelScope.launch {
            cloudAuthRepository.currentUser.collectLatest { user ->
                if (user == null) {
                    _uiState.update { it.copy(isLoading = false) }
                    return@collectLatest
                }

                var name = user.displayName.orEmpty()
                var avatar = user.avatarUrl

                try {
                    val profile = getUserProfileUseCase(user.uid).getOrNull()
                    if (profile != null) {
                        if (profile.displayName?.isNotBlank() == true) {
                            name = profile.displayName.orEmpty()
                        }
                        if (profile.avatarUrl?.isNotBlank() == true) {
                            avatar = profile.avatarUrl
                        }
                    }
                } catch (_: Exception) {
                    // Non-fatal, fallback to Firebase user
                }

                val initials = name.trim().split("\\s+".toRegex())
                    .filter { it.isNotEmpty() }
                    .take(2)
                    .map { it.first().uppercase() }
                    .joinToString("")
                    .ifEmpty { "P" }

                _uiState.update {
                    it.copy(
                        displayName = name,
                        email = user.email.orEmpty(),
                        avatarUrl = avatar,
                        initials = initials,
                        isLoading = false
                    )
                }
            }
        }
    }

    fun showSignOutSheet(show: Boolean) {
        _uiState.update { it.copy(showSignOutSheet = show) }
    }

    fun signOut() {
        if (_uiState.value.isLoading) return

        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            cloudAuthRepository.signOut()
            _uiState.update { it.copy(isLoading = false, isSignedOut = true, showSignOutSheet = false) }
        }
    }
}
