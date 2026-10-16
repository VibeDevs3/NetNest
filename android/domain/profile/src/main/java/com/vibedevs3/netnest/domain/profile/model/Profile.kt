package com.vibedevs3.netnest.domain.profile.model

data class Profile(
    val id: Int,
    val name: String,
    val description: String?,
    val enabled: Boolean,
    val policyId: Int?,
    val createdAt: String,
    val updatedAt: String
)
