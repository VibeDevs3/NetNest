package com.vibedevs3.netnest.core.ui.model

data class AssignableDeviceUiModel(
    val id: Int,
    val name: String,
    val ipAddress: String,
    val macAddress: String = "",
    val category: String,
    val connectedTime: String = "",
    val isConnected: Boolean = true,
    val currentProfileName: String? = null,
    val isSelected: Boolean = false
)
