package com.vibedevs3.netnest.feature.settings.more

import androidx.compose.runtime.Immutable
import com.vibedevs3.netnest.domain.health.model.DnsDiagnosticReport

@Immutable
data class MoreUiState(
    val displayName: String = "",
    val email: String = "",
    val avatarUrl: String? = null,
    val initials: String = "P",
    val isBoxPaired: Boolean = false,
    val isBoxReachable: Boolean = false,
    val boxName: String? = null,
    val boxModel: String? = null,
    val isLoading: Boolean = false,
    val isSignedOut: Boolean = false,
    val showSignOutSheet: Boolean = false,
    val showRouterAssistantSheet: Boolean = false,
    val dnsDiagnosticReport: DnsDiagnosticReport? = null
)
