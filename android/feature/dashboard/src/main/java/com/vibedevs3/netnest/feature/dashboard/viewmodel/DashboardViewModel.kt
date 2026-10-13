package com.vibedevs3.netnest.feature.dashboard.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vibedevs3.netnest.domain.auth.model.CloudUser
import com.vibedevs3.netnest.domain.auth.repository.CloudAuthRepository
import com.vibedevs3.netnest.feature.dashboard.model.UserUiModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val cloudAuthRepository: CloudAuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState(isLoading = true))
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    private val _navigationEvents = Channel<DashboardNavigationEvent>(Channel.BUFFERED)
    val navigationEvents = _navigationEvents.receiveAsFlow()

    init {
        observeCurrentUser()
    }

    private fun observeCurrentUser() {
        viewModelScope.launch {
            cloudAuthRepository.currentUser.collect { user ->
                _uiState.update { current ->
                    current.copy(
                        user = user?.toUiModel(),
                        isLoading = false
                    )
                }
            }
        }
    }

    fun signOut() {
        if (_uiState.value.isLoading) return
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            val result = cloudAuthRepository.signOut()
            _uiState.update { it.copy(isLoading = false) }
            if (result.isSuccess) {
                _navigationEvents.send(DashboardNavigationEvent.NavigateToAuth)
            } else {
                _uiState.update {
                    it.copy(errorMessage = result.exceptionOrNull()?.message ?: "Sign out failed")
                }
            }
        }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private fun CloudUser.toUiModel(): UserUiModel {
        val safeEmail = email ?: ""
        val safeName = displayName?.takeIf { it.isNotBlank() } ?: safeEmail.substringBefore("@")
        val initials = when {
            safeName.isNotBlank() -> safeName.take(2).uppercase()
            safeEmail.isNotBlank() -> safeEmail.take(2).uppercase()
            else -> "NN"
        }
        return UserUiModel(
            email = safeEmail,
            displayName = safeName,
            initials = initials
        )
    }
}
