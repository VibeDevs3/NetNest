package com.vibedevs3.netnest.feature.dashboard.model

data class FamilyGlanceUiModel(
    val id: Int,
    val name: String,
    val initials: String,
    val assignedDeviceCount: Int,
    val isProtected: Boolean,
    val statusText: String? = null,
    val avatarUrl: String? = null,
    val isBedtimeActive: Boolean = false
)
