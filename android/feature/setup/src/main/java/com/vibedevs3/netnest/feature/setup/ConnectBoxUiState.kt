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
 * Immutable UI model representing a verified discovered NetNest Box on the network.
 */
data class DiscoveredBoxUiModel(
    val serviceName: String,
    val hostAddress: String,
    val port: Int,
    val baseUrl: String,
    val isVerified: Boolean
)

/**
 * UI State for the Connect Box screen.
 */
data class ConnectBoxUiState(
    val configuredBoxUrl: String? = null,
    val hostInput: String = "",
    val portInput: String = "8000",
    val isScanning: Boolean = false,
    val hasScanned: Boolean = false,
    val discoveredBoxes: List<DiscoveredBoxUiModel> = emptyList(),
    val selectedBox: DiscoveredBoxUiModel? = null,
    val discoveryErrorMessage: UiText? = null,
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
