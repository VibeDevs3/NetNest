package com.vibedevs3.netnest.feature.dashboard.model

data class AssignableDeviceUiModel(
    val id: Int,
    val name: String,
    val ipAddress: String,
    val category: String,
    val currentProfileName: String? = null,
    val isSelected: Boolean = false
)
