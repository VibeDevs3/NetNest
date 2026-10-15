package com.vibedevs3.netnest.feature.dashboard.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vibedevs3.netnest.domain.auth.model.CloudUser
import com.vibedevs3.netnest.domain.auth.model.ProfileSyncState
import com.vibedevs3.netnest.domain.auth.repository.CloudAuthRepository
import com.vibedevs3.netnest.domain.auth.usecase.GetUserProfileUseCase
import com.vibedevs3.netnest.domain.auth.usecase.SyncUserProfileUseCase
import com.vibedevs3.netnest.feature.dashboard.model.UserUiModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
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
    private val cloudAuthRepository: CloudAuthRepository,
    private val getUserProfileUseCase: GetUserProfileUseCase,
    private val syncUserProfileUseCase: SyncUserProfileUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState(isLoading = true))
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    private val _navigationEvents = Channel<DashboardNavigationEvent>(Channel.BUFFERED)
    val navigationEvents = _navigationEvents.receiveAsFlow()

    private var currentUser: CloudUser? = null

    init {
        observeCurrentUser()
    }

    private fun observeCurrentUser() {
        viewModelScope.launch {
            cloudAuthRepository.currentUser.collect { user ->
                currentUser = user
                _uiState.update { current ->
                    current.copy(
                        user = user?.toUiModel(),
                        isLoading = false,
                        profileSyncState = if (user == null) ProfileSyncState.NotStarted else current.profileSyncState
                    )
                }
                if (user != null && _uiState.value.profileSyncState is ProfileSyncState.NotStarted) {
                    reconcileUserProfile(user)
                }
            }
        }
    }

    private fun reconcileUserProfile(user: CloudUser) {
        viewModelScope.launch {
            try {
                val profileResult = getUserProfileUseCase(user.uid)
                if (profileResult.isSuccess) {
                    val existing = profileResult.getOrNull()
                    if (existing != null) {
                        _uiState.update { current ->
                            val updatedDisplayName = existing.displayName?.takeIf { it.isNotBlank() } ?: current.user?.displayName ?: ""
                            val updatedInitials = when {
                                updatedDisplayName.isNotBlank() -> updatedDisplayName.take(2).uppercase()
                                current.user?.email?.isNotBlank() == true -> current.user.email.take(2).uppercase()
                                else -> "NN"
                            }
                            val updatedUser = current.user?.copy(
                                displayName = updatedDisplayName,
                                initials = updatedInitials,
                                role = existing.role ?: current.user.role,
                                avatarUrl = existing.avatarUrl ?: current.user.avatarUrl
                            )
                            current.copy(
                                profileSyncState = ProfileSyncState.Synced(existing),
                                user = updatedUser
                            )
                        }
                    } else {
                        // Profile missing in Supabase - lazy provision
                        val syncResult = syncUserProfileUseCase(user)
                        if (syncResult.isSuccess) {
                            val syncedProfile = syncResult.getOrThrow()
                            _uiState.update { current ->
                                val updatedDisplayName = syncedProfile.displayName?.takeIf { it.isNotBlank() } ?: current.user?.displayName ?: ""
                                val updatedInitials = when {
                                    updatedDisplayName.isNotBlank() -> updatedDisplayName.take(2).uppercase()
                                    current.user?.email?.isNotBlank() == true -> current.user.email.take(2).uppercase()
                                    else -> "NN"
                                }
                                val updatedUser = current.user?.copy(
                                    displayName = updatedDisplayName,
                                    initials = updatedInitials,
                                    role = syncedProfile.role ?: current.user.role,
                                    avatarUrl = syncedProfile.avatarUrl ?: current.user.avatarUrl
                                )
                                current.copy(
                                    profileSyncState = ProfileSyncState.Synced(syncedProfile),
                                    user = updatedUser
                                )
                            }
                        } else {
                            val err = syncResult.exceptionOrNull() ?: Exception("Failed to sync profile")
                            _uiState.update { it.copy(profileSyncState = ProfileSyncState.Failed(err, canRetry = true)) }
                        }
                    }
                } else {
                    val err = profileResult.exceptionOrNull() ?: Exception("Failed to get profile")
                    _uiState.update { it.copy(profileSyncState = ProfileSyncState.Failed(err, canRetry = true)) }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                _uiState.update { it.copy(profileSyncState = ProfileSyncState.Failed(t, canRetry = true)) }
            }
        }
    }

    fun retryProfileSync() {
        val user = currentUser ?: return
        if (_uiState.value.profileSyncState is ProfileSyncState.InProgress) return

        _uiState.update { it.copy(profileSyncState = ProfileSyncState.InProgress) }
        viewModelScope.launch {
            try {
                val syncResult = syncUserProfileUseCase(user)
                if (syncResult.isSuccess) {
                    val syncedProfile = syncResult.getOrThrow()
                    _uiState.update { current ->
                        val updatedDisplayName = syncedProfile.displayName?.takeIf { it.isNotBlank() } ?: current.user?.displayName ?: ""
                        val updatedInitials = when {
                            updatedDisplayName.isNotBlank() -> updatedDisplayName.take(2).uppercase()
                            current.user?.email?.isNotBlank() == true -> current.user.email.take(2).uppercase()
                            else -> "NN"
                        }
                        val updatedUser = current.user?.copy(
                            displayName = updatedDisplayName,
                            initials = updatedInitials,
                            role = syncedProfile.role ?: current.user.role,
                            avatarUrl = syncedProfile.avatarUrl ?: current.user.avatarUrl
                        )
                        current.copy(
                            profileSyncState = ProfileSyncState.Synced(syncedProfile),
                            user = updatedUser
                        )
                    }
                } else {
                    val err = syncResult.exceptionOrNull() ?: Exception("Failed to sync profile")
                    _uiState.update { it.copy(profileSyncState = ProfileSyncState.Failed(err, canRetry = true)) }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                _uiState.update { it.copy(profileSyncState = ProfileSyncState.Failed(t, canRetry = true)) }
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

    fun selectTab(tab: com.vibedevs3.netnest.feature.dashboard.model.DashboardTab) {
        _uiState.update { it.copy(selectedTab = tab) }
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
            initials = initials,
            avatarUrl = avatarUrl
        )
    }
}
