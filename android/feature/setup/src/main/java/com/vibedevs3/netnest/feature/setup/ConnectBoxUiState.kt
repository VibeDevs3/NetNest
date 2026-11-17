package com.vibedevs3.netnest.feature.setup

import com.vibedevs3.netnest.core.ui.text.UiText
import com.vibedevs3.netnest.domain.health.model.AvailableWifiNetwork

/**
 * Appliance hardware type for the setup guide.
 */
enum class ApplianceHardwareTab {
    NETNEST_ONE,
    NETNEST_LITE
}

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
    PROVISION_LITE_WIFI,
    LITE_CONNECTING_WAIT,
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
    val isVerified: Boolean,
    val model: String? = null
) {
    fun displayName(fallback: String): String =
        serviceName.trim().ifBlank { model?.trim().orEmpty() }.ifBlank { fallback }

    fun displayModel(): String? {
        val resolvedModel = model?.trim()?.takeIf { it.isNotBlank() } ?: return null
        val name = serviceName.trim()
        if (name.isBlank() || resolvedModel == name) return null
        return resolvedModel
    }

    fun isNetNestOne(oneName: String): Boolean =
        matchesNetNestOneIdentity(oneName, serviceName, model)
}

fun matchesNetNestOneIdentity(oneName: String, name: String?, model: String?): Boolean {
    val needle = oneName.trim()
    if (needle.isEmpty()) return false
    fun hit(value: String?): Boolean {
        val text = value?.trim().orEmpty()
        return text.equals(needle, ignoreCase = true) ||
            text.startsWith("$needle ", ignoreCase = true)
    }
    return hit(name) || hit(model)
}

fun ConnectBoxUiState.candidateDisplayName(fallback: String): String {
    val name = candidateServiceName?.trim().orEmpty()
    val model = candidateModel?.trim().orEmpty()
    return name.ifBlank { model }.ifBlank { fallback }
}

fun ConnectBoxUiState.candidateIsNetNestOne(oneName: String): Boolean =
    matchesNetNestOneIdentity(oneName, candidateServiceName, candidateModel)

/**
 * UI State for the Connect Box screen.
 */
data class ConnectBoxUiState(
    val wizardStep: SetupWizardStep = SetupWizardStep.RADAR_SCANNING,
    val configuredBoxUrl: String? = null,
    val candidateBaseUrl: String? = null,
    val candidateServiceName: String? = null,
    val candidateModel: String? = null,
    val candidateFlavor: String? = null,
    val selectedHardwareTab: ApplianceHardwareTab = ApplianceHardwareTab.NETNEST_ONE,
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
    val changePasscodeError: UiText? = null,

    // In-App Wi-Fi Provisioning Flow for NetNest Lite
    val showLiteWifiModal: Boolean = false,
    val isJoiningSetupAccessPoint: Boolean = false,
    val isSetupAccessPointJoined: Boolean = false,
    val isScanningWifi: Boolean = false,
    val availableWifiNetworks: List<AvailableWifiNetwork> = emptyList(),
    val selectedWifiSsid: String = "",
    val wifiPasswordInput: String = "",
    val liteAdminPasscode: String = "",
    val liteAdminPasscodeConfirm: String = "",
    val isProvisioningWifi: Boolean = false,
    val wifiProvisioningError: UiText? = null,
    val wifiProvisioningSuccess: Boolean = false,

    // Commercial Wi-Fi Network Hand-Off State
    val liteHandOffElapsedSec: Int = 0,
    val liteHandOffStep: Int = 1,
    val liteHandOffError: UiText? = null
)

/**
 * One-off navigation and snackbar events for Connect Box.
 */
sealed interface ConnectBoxEvent {
    data object ConnectionSaved : ConnectBoxEvent
    data class ShowMessage(val message: UiText) : ConnectBoxEvent
}
