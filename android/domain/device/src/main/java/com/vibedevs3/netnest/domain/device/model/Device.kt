package com.vibedevs3.netnest.domain.device.model

data class Device(
    val id: Int,
    val name: String,
    val ipAddress: String?,
    val networkIdentifier: String,
    val profileId: Int?,
    val overridePolicyId: Int?,
    val enabled: Boolean,
    val lastSeen: String?,
    val createdAt: String,
    val updatedAt: String
)
