package com.vibedevs3.netnest.feature.profiles.model

import androidx.compose.runtime.Immutable

@Immutable
data class AssignedDeviceChipUiModel(
    val id: Int,
    val name: String,
    val category: String
)

@Immutable
enum class ShortcutType {
    SCHEDULE,
    BLOCKED_APPS,
    WEB_FILTER,
    QUICK_SETUP
}

@Immutable
data class ChildShortcutUiModel(
    val id: String,
    val label: String,
    val type: ShortcutType,
    val isHighlighted: Boolean = false,
    val isPaused: Boolean = false
)

@Immutable
data class ProfileUiModel(
    val id: Int,
    val name: String,
    val description: String?,
    val isProtected: Boolean,
    val policyId: Int?,
    val policyName: String? = null,
    val linkedDeviceCount: Int,
    val linkedDeviceNames: List<String> = emptyList(),
    val linkedDevices: List<AssignedDeviceChipUiModel> = emptyList(),
    val shortcuts: List<ChildShortcutUiModel> = emptyList(),
    val avatarInitial: String,
    val avatarColorIndex: Int
)

@Immutable
data class PolicyUiOption(
    val id: Int,
    val name: String
)
