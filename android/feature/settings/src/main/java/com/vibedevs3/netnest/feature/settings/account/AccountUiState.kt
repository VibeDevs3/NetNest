package com.vibedevs3.netnest.feature.settings.account

import androidx.compose.runtime.Immutable
import com.vibedevs3.netnest.core.ui.text.UiText
import com.vibedevs3.netnest.domain.auth.model.FamilyRole

@Immutable
data class AccountUiState(
    val fullName: String = "",
    val email: String = "",
    val selectedRole: FamilyRole? = null,
    val remoteAvatarUrl: String? = null,
    val isLoading: Boolean = false,
    val isSigningOut: Boolean = false,
    val isSignedOut: Boolean = false,
    val showSignOutSheet: Boolean = false,
    val userMessage: UiText? = null,
    val error: UiText? = null
) {
    val initials: String
        get() {
            val parts = fullName.trim().split("\\s+".toRegex()).filter { it.isNotBlank() }
            return when {
                parts.size >= 2 -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
                parts.isNotEmpty() && parts[0].isNotEmpty() -> parts[0].take(2).uppercase()
                email.isNotBlank() -> email.take(2).uppercase()
                else -> "P"
            }
        }
}
