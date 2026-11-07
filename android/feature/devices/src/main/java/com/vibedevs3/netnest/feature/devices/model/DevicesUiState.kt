package com.vibedevs3.netnest.feature.devices.model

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
    val assignedProfileAvatarRes: Int? = null,
    val connectedTime: String? = null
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
    val isBoxConfigured: Boolean = false,
    val isBoxReachable: Boolean = false,
    val isDeviceListFresh: Boolean = false,
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val devices: List<DeviceUiModel> = emptyList(),
    val profiles: List<ProfileOptionUiModel> = emptyList(),
    val errorMessage: UiText? = null,
    val selectedDeviceForDetail: DeviceUiModel? = null,
    val selectedDeviceForRename: DeviceUiModel? = null,
    val renameInput: String = "",
    val isRenaming: Boolean = false,
    val selectedDeviceForProfileAssignment: DeviceUiModel? = null,
    val isAssigningProfile: Boolean = false,
    val updatingDeviceId: Int? = null
)

/**
 * One-off navigation and snackbar events for Devices screen.
 */
sealed interface DevicesEvent {
    data object NavigateToConnectBox : DevicesEvent
    data class ShowMessage(val message: UiText) : DevicesEvent
}
