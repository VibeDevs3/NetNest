package com.vibedevs3.netnest.feature.settings.more

import androidx.compose.runtime.Immutable

@Immutable
data class MoreUiState(
    val displayName: String = "",
    val email: String = "",
    val avatarUrl: String? = null,
    val initials: String = "P",
    val isLoading: Boolean = false,
    val isSignedOut: Boolean = false,
    val showSignOutSheet: Boolean = false
)
