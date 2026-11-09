package com.vibedevs3.netnest.feature.settings.account

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vibedevs3.netnest.core.ui.text.UiText
import com.vibedevs3.netnest.domain.auth.model.CloudUser
import com.vibedevs3.netnest.domain.auth.model.FamilyRole
import com.vibedevs3.netnest.domain.auth.repository.AvatarStorageRepository
import com.vibedevs3.netnest.domain.auth.repository.CloudAuthRepository
import com.vibedevs3.netnest.domain.auth.usecase.GetUserProfileUseCase
import com.vibedevs3.netnest.domain.auth.usecase.SyncUserProfileUseCase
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
    private val syncUserProfileUseCase: SyncUserProfileUseCase,
    private val avatarStorageRepository: AvatarStorageRepository,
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
                // Non-fatal, use Firebase auth fallback
            }

            _uiState.update { current ->
                current.copy(
                    fullName = displayName,
                    email = user.email.orEmpty(),
                    selectedRole = resolvedRole,
                    remoteAvatarUrl = avatarUrl,
                    initialFullName = displayName,
                    initialRole = resolvedRole,
                    initialAvatarUrl = avatarUrl,
                    isLoading = false,
                    isAvatarRemoved = false,
                    selectedAvatarBytes = null
                )
            }
        }
    }

    fun setFullName(name: String) {
        _uiState.update { it.copy(fullName = name, error = null) }
    }

    fun setRole(role: FamilyRole) {
        _uiState.update { it.copy(selectedRole = role, error = null) }
    }

    fun setAvatarBytes(bytes: ByteArray?) {
        _uiState.update {
            it.copy(
                selectedAvatarBytes = bytes,
                isAvatarRemoved = false,
                error = null
            )
        }
    }

    fun removeAvatar() {
        _uiState.update {
            it.copy(
                selectedAvatarBytes = null,
                remoteAvatarUrl = null,
                isAvatarRemoved = true,
                error = null
            )
        }
    }

    fun setCompressing(isCompressing: Boolean) {
        _uiState.update { it.copy(isCompressingImage = isCompressing) }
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

    fun updateProfile() {
        val currentState = _uiState.value
        if (currentState.isSaving) return

        val trimmedName = currentState.fullName.trim()
        if (trimmedName.isBlank()) {
            _uiState.update {
                it.copy(error = UiText.StringResource(R.string.account_error_name_empty))
            }
            return
        }

        if (trimmedName.length < 2 || trimmedName.length > 70) {
            _uiState.update {
                it.copy(error = UiText.StringResource(R.string.account_error_name_invalid))
            }
            return
        }

        val role = currentState.selectedRole
        if (role == null) {
            _uiState.update {
                it.copy(error = UiText.StringResource(R.string.account_error_role_required))
            }
            return
        }

        val user = currentUser
        if (user == null) {
            _uiState.update {
                it.copy(error = UiText.StringResource(R.string.account_error_generic))
            }
            return
        }

        _uiState.update { it.copy(isSaving = true, error = null) }

        viewModelScope.launch {
            var updatedAvatarUrl: String? = null

            // 1. Upload new avatar bytes to Supabase Storage if picked
            if (currentState.selectedAvatarBytes != null) {
                val uploadResult = avatarStorageRepository.uploadAvatar(user.uid, currentState.selectedAvatarBytes)
                if (uploadResult.isSuccess) {
                    updatedAvatarUrl = uploadResult.getOrThrow()
                } else {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            error = UiText.StringResource(R.string.account_error_avatar_failed)
                        )
                    }
                    return@launch
                }
            } else if (!currentState.isAvatarRemoved) {
                updatedAvatarUrl = currentState.remoteAvatarUrl
            }

            // 2. Update Firebase Auth Profile
            val authResult = cloudAuthRepository.updateProfile(trimmedName, updatedAvatarUrl)
            if (authResult.isFailure) {
                val message = authResult.exceptionOrNull()?.message
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        error = if (message != null) UiText.DynamicString(message) else UiText.StringResource(R.string.account_error_generic)
                    )
                }
                return@launch
            }

            val updatedUser = authResult.getOrThrow()
            currentUser = updatedUser

            // 3. Sync to Supabase PostgreSQL Profile
            val syncResult = syncUserProfileUseCase(
                user = updatedUser,
                provider = user.provider,
                avatarUrl = updatedAvatarUrl,
                role = role.storageKey,
                clearAvatar = currentState.isAvatarRemoved
            )

            if (syncResult.isSuccess) {
                _uiState.update { current ->
                    current.copy(
                        fullName = trimmedName,
                        selectedRole = role,
                        remoteAvatarUrl = updatedAvatarUrl,
                        selectedAvatarBytes = null,
                        initialFullName = trimmedName,
                        initialRole = role,
                        initialAvatarUrl = updatedAvatarUrl,
                        isAvatarRemoved = false,
                        isSaving = false,
                        userMessage = UiText.StringResource(R.string.account_update_success),
                        error = null
                    )
                }
            } else {
                val message = syncResult.exceptionOrNull()?.message
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        error = if (message != null) UiText.DynamicString(message) else UiText.StringResource(R.string.account_error_generic)
                    )
                }
            }
        }
    }

    fun signOut() {
        if (_uiState.value.isSaving) return

        _uiState.update { it.copy(isSaving = true, error = null) }
        viewModelScope.launch {
            cloudAuthRepository.signOut()
            _uiState.update { it.copy(isSaving = false, isSignedOut = true, showSignOutSheet = false) }
        }
    }
}
