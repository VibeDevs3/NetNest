package com.vibedevs3.netnest.feature.setup

import com.vibedevs3.netnest.core.ui.text.UiText

/**
 * Connection state of the configured NetNest Box.
 */
enum class BoxConnectionState {
    NOT_CONFIGURED,
    CHECKING,
    REACHABLE,
    UNREACHABLE
}

/**
 * mDNS discovery lifecycle status.
 */
enum class BoxDiscoveryStatus {
    IDLE,
    SCANNING,
    COMPLETED_WITH_RESULTS,
    COMPLETED_NO_RESULTS,
    CANCELLED,
    ERROR
}

/**
 * Local Box Admin authentication modal mode.
 */
enum class AdminAuthMode {
    LOGIN,
    SETUP
}

/**
 * Firewalla-style step-by-step wizard phases for Box pairing flow.
 */
enum class SetupWizardStep {
    HARDWARE_GUIDE,
    RADAR_SCANNING,
    CANDIDATES_DISCOVERED,
    NO_BOX_FOUND,
    SECURE_NEW_BOX,
    ENTER_BOX_PASSCODE,
    ACTIVE_CONNECTED
}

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
    val wizardStep: SetupWizardStep = SetupWizardStep.HARDWARE_GUIDE,
    val configuredBoxUrl: String? = null,
    val candidateBaseUrl: String? = null,
    val candidateServiceName: String? = null,
    val connectionState: BoxConnectionState = BoxConnectionState.NOT_CONFIGURED,
    val discoveryStatus: BoxDiscoveryStatus = BoxDiscoveryStatus.IDLE,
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
    val successMessage: UiText? = null,

    // Nearby Devices runtime permission status
    val isNearbyPermissionGranted: Boolean = false,
    val showPermissionRationale: Boolean = false,

    // Box Admin Authentication & Passcode Setup State
    val isAdminAuthenticated: Boolean = false,
    val adminUsername: String? = null,
    val isAdminAuthenticating: Boolean = false,
    val showAdminAuthSheet: Boolean = false,
    val adminAuthMode: AdminAuthMode = AdminAuthMode.LOGIN,
    val adminPasswordInput: String = "",
    val adminPasswordConfirmInput: String = "",
    val adminAuthError: UiText? = null,

    // Change Box Passcode Dialog State
    val showChangePasscodeDialog: Boolean = false,
    val currentPasswordInput: String = "",
    val newPasswordInput: String = "",
    val newPasswordConfirmInput: String = "",
    val isChangingPasscode: Boolean = false,
    val changePasscodeError: UiText? = null
)

/**
 * One-off navigation and snackbar events for Connect Box.
 */
sealed interface ConnectBoxEvent {
    data object ConnectionSaved : ConnectBoxEvent
    data class ShowMessage(val message: UiText) : ConnectBoxEvent
}
