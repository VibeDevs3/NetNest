package com.vibedevs3.netnest.feature.settings.account

import androidx.compose.runtime.Immutable
import com.vibedevs3.netnest.core.ui.text.UiText
import com.vibedevs3.netnest.domain.auth.model.FamilyRole

@Immutable
data class EditProfileUiState(
    val fullName: String = "",
    val email: String = "",
    val selectedRole: FamilyRole? = null,
    val selectedAvatarBytes: ByteArray? = null,
    val remoteAvatarUrl: String? = null,
    val isAvatarRemoved: Boolean = false,
    val initialFullName: String = "",
    val initialRole: FamilyRole? = null,
    val initialAvatarUrl: String? = null,
    val isCompressingImage: Boolean = false,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val isSuccess: Boolean = false,
    val error: UiText? = null
) {
    val isDirty: Boolean
        get() = fullName.trim() != initialFullName.trim() ||
                selectedRole != initialRole ||
                selectedAvatarBytes != null ||
                (isAvatarRemoved && !initialAvatarUrl.isNullOrBlank())

    val isValid: Boolean
        get() {
            val trimmed = fullName.trim()
            return trimmed.length in 2..70 && selectedRole != null
        }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as EditProfileUiState

        if (fullName != other.fullName) return false
        if (email != other.email) return false
        if (selectedRole != other.selectedRole) return false
        if (selectedAvatarBytes != null) {
            if (other.selectedAvatarBytes == null) return false
            if (!selectedAvatarBytes.contentEquals(other.selectedAvatarBytes)) return false
        } else if (other.selectedAvatarBytes != null) return false
        if (remoteAvatarUrl != other.remoteAvatarUrl) return false
        if (isAvatarRemoved != other.isAvatarRemoved) return false
        if (initialFullName != other.initialFullName) return false
        if (initialRole != other.initialRole) return false
        if (initialAvatarUrl != other.initialAvatarUrl) return false
        if (isCompressingImage != other.isCompressingImage) return false
        if (isLoading != other.isLoading) return false
        if (isSaving != other.isSaving) return false
        if (isSuccess != other.isSuccess) return false
        if (error != other.error) return false

        return true
    }

    override fun hashCode(): Int {
        var result = fullName.hashCode()
        result = 31 * result + email.hashCode()
        result = 31 * result + (selectedRole?.hashCode() ?: 0)
        result = 31 * result + (selectedAvatarBytes?.contentHashCode() ?: 0)
        result = 31 * result + (remoteAvatarUrl?.hashCode() ?: 0)
        result = 31 * result + isAvatarRemoved.hashCode()
        result = 31 * result + initialFullName.hashCode()
        result = 31 * result + (initialRole?.hashCode() ?: 0)
        result = 31 * result + (initialAvatarUrl?.hashCode() ?: 0)
        result = 31 * result + isCompressingImage.hashCode()
        result = 31 * result + isLoading.hashCode()
        result = 31 * result + isSaving.hashCode()
        result = 31 * result + isSuccess.hashCode()
        result = 31 * result + (error?.hashCode() ?: 0)
        return result
    }
}
