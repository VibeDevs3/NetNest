package com.vibedevs3.netnest.feature.auth.viewmodel

import android.content.Context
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
import com.vibedevs3.netnest.feature.auth.R
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

data class ProfileSetupUiState(
    val fullName: String = "",
    val selectedRole: FamilyRole? = null,
    val selectedAvatarBytes: ByteArray? = null,
    val remoteAvatarUrl: String? = null,
    val isCompressingImage: Boolean = false,
    val isAvatarUploading: Boolean = false,
    val isLoading: Boolean = false,
    val isSuccess: Boolean = false,
    val avatarUploadError: Boolean = false,
    val canSkipAvatar: Boolean = false,
    val roleError: Boolean = false,
    val error: UiText? = null
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as ProfileSetupUiState

        if (fullName != other.fullName) return false
        if (selectedRole != other.selectedRole) return false
        if (selectedAvatarBytes != null) {
            if (other.selectedAvatarBytes == null) return false
            if (!selectedAvatarBytes.contentEquals(other.selectedAvatarBytes)) return false
        } else if (other.selectedAvatarBytes != null) return false
        if (remoteAvatarUrl != other.remoteAvatarUrl) return false
        if (isCompressingImage != other.isCompressingImage) return false
        if (isAvatarUploading != other.isAvatarUploading) return false
        if (isLoading != other.isLoading) return false
        if (isSuccess != other.isSuccess) return false
        if (avatarUploadError != other.avatarUploadError) return false
        if (canSkipAvatar != other.canSkipAvatar) return false
        if (roleError != other.roleError) return false
        if (error != other.error) return false

        return true
    }

    override fun hashCode(): Int {
        var result = fullName.hashCode()
        result = 31 * result + (selectedRole?.hashCode() ?: 0)
        result = 31 * result + (selectedAvatarBytes?.contentHashCode() ?: 0)
        result = 31 * result + (remoteAvatarUrl?.hashCode() ?: 0)
        result = 31 * result + isCompressingImage.hashCode()
        result = 31 * result + isAvatarUploading.hashCode()
        result = 31 * result + isLoading.hashCode()
        result = 31 * result + isSuccess.hashCode()
        result = 31 * result + avatarUploadError.hashCode()
        result = 31 * result + canSkipAvatar.hashCode()
        result = 31 * result + roleError.hashCode()
        result = 31 * result + (error?.hashCode() ?: 0)
        return result
    }
}

@HiltViewModel
class ProfileSetupViewModel @Inject constructor(
    private val cloudAuthRepository: CloudAuthRepository,
    private val syncUserProfileUseCase: SyncUserProfileUseCase,
    private val getUserProfileUseCase: GetUserProfileUseCase,
    private val avatarStorageRepository: AvatarStorageRepository,
    private val savedStateHandle: SavedStateHandle,
    @param:ApplicationContext private val context: Context
) : ViewModel() {

    private val initialRoleKey = savedStateHandle.get<String>(KEY_ROLE)
    private var avatarExplicitlyRemoved = savedStateHandle.get<Boolean>(KEY_AVATAR_REMOVED) ?: false

    private val _uiState = MutableStateFlow(
        ProfileSetupUiState(
            fullName = savedStateHandle.get<String>(KEY_FULL_NAME).orEmpty(),
            selectedRole = FamilyRole.fromStorageKey(initialRoleKey)
        )
    )
    val uiState: StateFlow<ProfileSetupUiState> = _uiState.asStateFlow()

    private var currentUser: CloudUser? = null

    init {
        viewModelScope.launch {
            cloudAuthRepository.currentUser.collect { user ->
                currentUser = user
                if (user != null && _uiState.value.selectedAvatarBytes == null) {
                    val diskBytes = readPendingAvatarFromDisk(user.uid)
                    if (diskBytes != null) {
                        _uiState.update { it.copy(selectedAvatarBytes = diskBytes) }
                    }
                }
                if (user?.displayName?.isNotBlank() == true && _uiState.value.fullName.isBlank()) {
                    setFullName(user.displayName.orEmpty())
                }
                if (!avatarExplicitlyRemoved && _uiState.value.selectedAvatarBytes == null && _uiState.value.remoteAvatarUrl == null) {
                    val userPhoto = user?.avatarUrl
                    if (!userPhoto.isNullOrBlank()) {
                        _uiState.update { it.copy(remoteAvatarUrl = userPhoto) }
                    }
                }
                if (user != null) {
                    loadExistingProfile(user.uid)
                }
            }
        }
    }

    private suspend fun loadExistingProfile(userId: String) {
        try {
            val profile = getUserProfileUseCase(userId).getOrNull() ?: return
            if (_uiState.value.fullName.isBlank() && !profile.displayName.isNullOrBlank()) {
                setFullName(profile.displayName.orEmpty())
            }
            if (_uiState.value.selectedRole == null && profile.role != null) {
                val restoredRole = FamilyRole.fromStorageKey(profile.role)
                if (restoredRole != null) {
                    setRole(restoredRole)
                }
            }
            if (!avatarExplicitlyRemoved && _uiState.value.selectedAvatarBytes == null) {
                val remotePhoto = profile.avatarUrl ?: currentUser?.avatarUrl
                if (!remotePhoto.isNullOrBlank()) {
                    _uiState.update { it.copy(remoteAvatarUrl = remotePhoto) }
                }
            }
        } catch (_: Exception) {
            // Non-fatal profile prefetch failure
        }
    }

    fun setFullName(name: String) {
        savedStateHandle[KEY_FULL_NAME] = name
        _uiState.update { it.copy(fullName = name, error = if (!it.roleError) null else it.error) }
    }

    fun setRole(role: FamilyRole) {
        savedStateHandle[KEY_ROLE] = role.storageKey
        _uiState.update { it.copy(selectedRole = role, roleError = false, error = if (it.roleError) null else it.error) }
    }

    fun setAvatarBytes(bytes: ByteArray?) {
        if (bytes != null) {
            avatarExplicitlyRemoved = false
            savedStateHandle[KEY_AVATAR_REMOVED] = false
        }
        _uiState.update {
            it.copy(
                selectedAvatarBytes = bytes,
                avatarUploadError = false,
                canSkipAvatar = false
            )
        }
        val uid = currentUser?.uid
        if (uid != null) {
            if (bytes != null) {
                savePendingAvatarToDisk(uid, bytes)
            } else {
                clearPendingAvatarFromDisk(uid)
            }
        }
    }

    fun removeAvatar() {
        avatarExplicitlyRemoved = true
        savedStateHandle[KEY_AVATAR_REMOVED] = true
        setAvatarBytes(null)
        _uiState.update { it.copy(remoteAvatarUrl = null) }
    }

    fun setCompressing(isCompressing: Boolean) {
        _uiState.update { it.copy(isCompressingImage = isCompressing) }
    }

    fun setErrorMessage(message: UiText) {
        _uiState.update { it.copy(error = message) }
    }

    fun setErrorMessage(message: String) {
        _uiState.update { it.copy(error = UiText.DynamicString(message)) }
    }

    fun completeProfileSetup(skipFailedAvatar: Boolean = false) {
        if (_uiState.value.isLoading) return

        val trimmedName = _uiState.value.fullName.trim()
        if (trimmedName.isBlank()) {
            _uiState.update {
                it.copy(
                    error = UiText.StringResource(R.string.auth_validation_empty_full_name),
                    roleError = false
                )
            }
            return
        }
        if (trimmedName.length < 2 || trimmedName.length > 70) {
            _uiState.update {
                it.copy(
                    error = UiText.StringResource(R.string.auth_validation_invalid_full_name),
                    roleError = false
                )
            }
            return
        }

        val selectedRole = _uiState.value.selectedRole
        if (selectedRole == null) {
            _uiState.update {
                it.copy(
                    error = UiText.StringResource(com.vibedevs3.netnest.core.ui.R.string.profile_setup_error_role_required),
                    roleError = true
                )
            }
            return
        }

        _uiState.update { it.copy(isLoading = true, error = null, roleError = false) }

        viewModelScope.launch {
            val user = currentUser ?: cloudAuthRepository.currentUser.firstOrNull()
            if (user == null) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = UiText.StringResource(R.string.auth_error_default)
                    )
                }
                return@launch
            }

            var avatarUrl: String? = null
            val avatarBytes = _uiState.value.selectedAvatarBytes
            val remoteUrl = _uiState.value.remoteAvatarUrl

            if (avatarBytes != null && !skipFailedAvatar) {
                _uiState.update { it.copy(isAvatarUploading = true, avatarUploadError = false) }
                val uploadResult = avatarStorageRepository.uploadAvatar(user.uid, avatarBytes)
                _uiState.update { it.copy(isAvatarUploading = false) }

                if (uploadResult.isSuccess) {
                    avatarUrl = uploadResult.getOrThrow()
                    clearPendingAvatarFromDisk(user.uid)
                } else {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            avatarUploadError = true,
                            canSkipAvatar = true,
                            error = UiText.StringResource(R.string.profile_setup_avatar_upload_failed)
                        )
                    }
                    return@launch
                }
            } else if (skipFailedAvatar) {
                clearPendingAvatarFromDisk(user.uid)
            } else if (!avatarExplicitlyRemoved && !remoteUrl.isNullOrBlank()) {
                avatarUrl = remoteUrl
            }

            val updateResult = cloudAuthRepository.updateProfile(trimmedName, avatarUrl)
            if (updateResult.isFailure) {
                val message = updateResult.exceptionOrNull()?.message
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = if (message != null) UiText.DynamicString(message) else UiText.StringResource(R.string.auth_error_default)
                    )
                }
                return@launch
            }

            val updatedUser = updateResult.getOrThrow()
            val syncResult = syncUserProfileUseCase(
                user = updatedUser,
                provider = user.provider,
                avatarUrl = avatarUrl,
                role = selectedRole.storageKey,
                clearAvatar = avatarExplicitlyRemoved
            )
            if (syncResult.isSuccess) {
                clearPendingAvatarFromDisk(user.uid)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isSuccess = true,
                        error = null
                    )
                }
            } else {
                val message = syncResult.exceptionOrNull()?.message
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = if (message != null) UiText.DynamicString(message) else UiText.StringResource(R.string.auth_error_default)
                    )
                }
            }
        }
    }

    fun signOut() {
        if (_uiState.value.isLoading) return

        _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            clearAllPendingAvatarsFromDisk()
            savedStateHandle.remove<String>(KEY_FULL_NAME)
            savedStateHandle.remove<String>(KEY_ROLE)
            savedStateHandle.remove<Boolean>(KEY_AVATAR_REMOVED)
            avatarExplicitlyRemoved = false
            cloudAuthRepository.signOut()
            _uiState.update { ProfileSetupUiState() }
        }
    }

    fun dismissError() {
        _uiState.update { it.copy(error = null, roleError = false) }
    }

    private fun getPendingAvatarFile(uid: String): File {
        return File(context.cacheDir, "pending_avatar_${uid}.webp")
    }

    private fun savePendingAvatarToDisk(uid: String, bytes: ByteArray) {
        try {
            getPendingAvatarFile(uid).writeBytes(bytes)
        } catch (_: Exception) {
            // Non-fatal cache write failure
        }
    }

    private fun readPendingAvatarFromDisk(uid: String): ByteArray? {
        return try {
            val file = getPendingAvatarFile(uid)
            if (file.exists()) file.readBytes() else null
        } catch (_: Exception) {
            null
        }
    }

    private fun clearPendingAvatarFromDisk(uid: String) {
        try {
            val file = getPendingAvatarFile(uid)
            if (file.exists()) file.delete()
        } catch (_: Exception) {
            // Ignore
        }
    }

    private fun clearAllPendingAvatarsFromDisk() {
        try {
            context.cacheDir.listFiles { file ->
                file.name.startsWith("pending_avatar_") && file.name.endsWith(".webp")
            }?.forEach { it.delete() }
        } catch (_: Exception) {
            // Ignore
        }
    }

    companion object {
        const val KEY_FULL_NAME = "key_profile_setup_full_name"
        const val KEY_ROLE = "key_profile_setup_role"
        const val KEY_AVATAR_REMOVED = "key_profile_setup_avatar_removed"
    }
}
