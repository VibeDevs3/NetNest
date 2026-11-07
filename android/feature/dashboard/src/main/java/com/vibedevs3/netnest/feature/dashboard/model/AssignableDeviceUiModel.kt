package com.vibedevs3.netnest.feature.dashboard.model

data class AssignableDeviceUiModel(
    val id: Int,
    val name: String,
    val ipAddress: String,
    val macAddress: String = "",
    val category: String,
    val connectedTime: String = "",
    val isConnected: Boolean = true,
    val assignedProfileId: Int? = null,
    val currentProfileName: String? = null,
    val isAssignedToCurrentProfile: Boolean = false,
    val isProtectionEnabled: Boolean = true,
    val isSelected: Boolean = false
)
