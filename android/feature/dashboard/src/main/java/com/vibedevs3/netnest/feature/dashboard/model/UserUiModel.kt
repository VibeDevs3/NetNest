package com.vibedevs3.netnest.feature.dashboard.model

data class UserUiModel(
    val email: String,
    val displayName: String,
    val initials: String,
    val role: String? = null,
    val avatarUrl: String? = null
)
