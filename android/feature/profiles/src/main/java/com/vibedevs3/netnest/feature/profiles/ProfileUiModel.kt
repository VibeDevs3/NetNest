package com.vibedevs3.netnest.feature.profiles

import androidx.compose.runtime.Immutable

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
    val avatarInitial: String,
    val avatarColorIndex: Int
)

@Immutable
data class PolicyUiOption(
    val id: Int,
    val name: String
)

