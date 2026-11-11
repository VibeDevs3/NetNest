package com.vibedevs3.netnest.feature.settings.more

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vibedevs3.netnest.domain.auth.repository.AppSettingsRepository
import com.vibedevs3.netnest.domain.auth.repository.CloudAuthRepository
import com.vibedevs3.netnest.domain.auth.usecase.GetUserProfileUseCase
import com.vibedevs3.netnest.domain.health.usecase.DiagnoseDnsHealthUseCase
import com.vibedevs3.netnest.domain.health.usecase.GetSystemInfoUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MoreViewModel @Inject constructor(
    private val cloudAuthRepository: CloudAuthRepository,
    private val getUserProfileUseCase: GetUserProfileUseCase,
    private val appSettingsRepository: AppSettingsRepository,
    private val getSystemInfoUseCase: GetSystemInfoUseCase,
    private val diagnoseDnsHealthUseCase: DiagnoseDnsHealthUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(MoreUiState(isLoading = true))
    val uiState: StateFlow<MoreUiState> = _uiState.asStateFlow()

    init {
        observeCurrentUser()
        observeBoxIdentity()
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

    private fun observeBoxIdentity() {
        viewModelScope.launch {
            appSettingsRepository.boxBaseUrl.collectLatest { result ->
                val paired = !result.getOrNull().isNullOrBlank()
                if (!paired) {
                    _uiState.update {
                        it.copy(
                            isBoxPaired = false,
                            isBoxReachable = false,
                            boxName = null,
                            boxModel = null
                        )
                    }
                    return@collectLatest
                }
                val info = runCatching { getSystemInfoUseCase().getOrNull() }.getOrNull()
                _uiState.update {
                    it.copy(
                        isBoxPaired = true,
                        isBoxReachable = info != null,
                        boxName = info?.boxName?.takeIf { name -> name.isNotBlank() },
                        boxModel = info?.boxModel?.takeIf { model -> model.isNotBlank() }
                    )
                }
            }
        }
    }

    fun showSignOutSheet(show: Boolean) {
        _uiState.update { it.copy(showSignOutSheet = show) }
    }

    fun openRouterAssistant() {
        _uiState.update { it.copy(showRouterAssistantSheet = true) }
        viewModelScope.launch {
            val boxUrl = runCatching {
                appSettingsRepository.boxBaseUrl.first().getOrNull()
            }.getOrNull()
            val report = runCatching { diagnoseDnsHealthUseCase(boxUrl) }.getOrNull()
            _uiState.update { it.copy(dnsDiagnosticReport = report) }
        }
    }

    fun dismissRouterAssistant() {
        _uiState.update { it.copy(showRouterAssistantSheet = false) }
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
