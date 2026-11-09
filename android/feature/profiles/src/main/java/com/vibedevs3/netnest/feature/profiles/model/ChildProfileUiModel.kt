package com.vibedevs3.netnest.feature.profiles.model

import androidx.compose.runtime.Immutable

@Immutable
data class AssignedDeviceChipUiModel(
    val id: Int,
    val name: String,
    val category: String
)

@Immutable
data class SchedulePillUiModel(
    val id: Int,
    val name: String,
    val timeRange: String,
    val isEnabled: Boolean
)

@Immutable
data class ChildOverviewUiModel(
    val blockedAppIcons: List<Int> = emptyList(),
    val overflowCount: Int = 0,
    val activeSchedules: List<SchedulePillUiModel> = emptyList(),
    val contentFilterSummary: String? = null
) {
    val hasAnyActiveControls: Boolean
        get() = blockedAppIcons.isNotEmpty() || activeSchedules.isNotEmpty() || !contentFilterSummary.isNullOrBlank()
}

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
    val overview: ChildOverviewUiModel = ChildOverviewUiModel(),
    val avatarInitial: String,
    val avatarColorIndex: Int
)

@Immutable
data class PolicyUiOption(
    val id: Int,
    val name: String
)
