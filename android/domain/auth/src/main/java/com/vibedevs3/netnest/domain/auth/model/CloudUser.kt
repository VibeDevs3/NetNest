package com.vibedevs3.netnest.domain.auth.model

data class CloudUser(
    val uid: String,
    val email: String?,
    val displayName: String?,
    val avatarUrl: String? = null,
    val isEmailVerified: Boolean = false,
    val provider: String = "password"
)
