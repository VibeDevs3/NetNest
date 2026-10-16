package com.vibedevs3.netnest.feature.devices

import com.vibedevs3.netnest.core.ui.text.UiText

/**
 * Immutable UI model representing a device discovered or managed by NetNest.
 */
data class DeviceUiModel(
    val id: Int,
    val name: String,
    val ipAddress: String,
    val macAddress: String,
    val isOnline: Boolean,
    val isProtected: Boolean,
    val isBlocked: Boolean,
    val assignedProfileName: String? = null
)

/**
 * UI State for the Devices screen.
 */
data class DevicesUiState(
    val isBoxConnected: Boolean = false,
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val devices: List<DeviceUiModel> = emptyList(),
    val errorMessage: UiText? = null,
    val selectedDeviceForRename: DeviceUiModel? = null,
    val renameInput: String = "",
    val isRenaming: Boolean = false,
    val selectedDeviceForDelete: DeviceUiModel? = null,
    val isDeleting: Boolean = false,
    val updatingDeviceId: Int? = null
)

/**
 * One-off navigation and snackbar events for Devices screen.
 */
sealed interface DevicesEvent {
    data object NavigateToConnectBox : DevicesEvent
    data class ShowMessage(val message: UiText) : DevicesEvent
}
