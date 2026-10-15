package com.vibedevs3.netnest.feature.setup

import com.vibedevs3.netnest.core.ui.text.UiText

/**
 * Immutable UI model representing the tested health of a Box.
 */
data class ConnectionProbeUiModel(
    val isHealthy: Boolean,
    val isDnsActive: Boolean,
    val statusText: String,
    val apiStatus: String,
    val dnsEngineStatus: String
)

/**
 * UI State for the Connect Box screen.
 */
data class ConnectBoxUiState(
    val configuredBoxUrl: String? = null,
    val hostInput: String = "",
    val portInput: String = "8000",
    val isTesting: Boolean = false,
    val isSaving: Boolean = false,
    val probeResult: ConnectionProbeUiModel? = null,
    val errorMessage: UiText? = null,
    val successMessage: UiText? = null
)

/**
 * One-off navigation and snackbar events for Connect Box.
 */
sealed interface ConnectBoxEvent {
    data object ConnectionSaved : ConnectBoxEvent
    data class ShowMessage(val message: UiText) : ConnectBoxEvent
}
