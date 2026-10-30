package com.vibedevs3.netnest.feature.devices

import com.vibedevs3.netnest.core.ui.text.UiText

/**
 * Immutable UI model representing a profile option in the assignment bottom sheet.
 */
data class ProfileOptionUiModel(
    val id: Int,
    val name: String,
    val description: String? = null
)

/**
 * Immutable UI model representing a policy option in the policy override bottom sheet.
 */
data class PolicyOptionUiModel(
    val id: Int,
    val name: String
)

/**
 * Immutable UI model representing a device discovered or managed by NetNest.
 */
data class DeviceUiModel(
    val id: Int,
    val name: String,
    val customName: String? = null,
    val brand: String? = null,
    val model: String? = null,
    val deviceCategory: String = "generic",
    val confidenceScore: Float = 0.0f,
    val ipAddress: String?,
    val macAddress: String,
    val isOnline: Boolean,
    val isProtected: Boolean,
    val isBlocked: Boolean,
    val assignedProfileId: Int? = null,
    val assignedProfileName: String? = null,
    val overridePolicyId: Int? = null,
    val overridePolicyName: String? = null
) {
    val headline: String
        get() = if (!customName.isNullOrBlank()) {
            customName
        } else if (!model.isNullOrBlank()) {
            model
        } else {
            name
        }

    val secondaryModel: String?
        get() = if (!customName.isNullOrBlank() && !model.isNullOrBlank() && model != customName) {
            model
        } else null
}

/**
 * UI State for the Devices screen.
 */
data class DevicesUiState(
    val isBoxConnected: Boolean = false,
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val devices: List<DeviceUiModel> = emptyList(),
    val profiles: List<ProfileOptionUiModel> = emptyList(),
    val policies: List<PolicyOptionUiModel> = emptyList(),
    val errorMessage: UiText? = null,
    val selectedDeviceForDetail: DeviceUiModel? = null,
    val selectedDeviceForRename: DeviceUiModel? = null,
    val renameInput: String = "",
    val isRenaming: Boolean = false,
    val selectedDeviceForDelete: DeviceUiModel? = null,
    val isDeleting: Boolean = false,
    val selectedDeviceForProfileAssignment: DeviceUiModel? = null,
    val isAssigningProfile: Boolean = false,
    val selectedDeviceForPolicyOverride: DeviceUiModel? = null,
    val isAssigningPolicyOverride: Boolean = false,
    val updatingDeviceId: Int? = null
)

/**
 * One-off navigation and snackbar events for Devices screen.
 */
sealed interface DevicesEvent {
    data object NavigateToConnectBox : DevicesEvent
    data class ShowMessage(val message: UiText) : DevicesEvent
}
