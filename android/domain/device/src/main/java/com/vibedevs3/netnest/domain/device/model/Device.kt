package com.vibedevs3.netnest.domain.device.model

/**
 * Sentinel passed to the backend to clear a device's profile assignment.
 * The backend maps any profile id <= 0 to `None`; `null` is omitted from the
 * serialized request body, so it cannot be used to unassign a device.
 */
const val PROFILE_ID_NONE = 0

data class Device(
    val id: Int,
    val name: String,
    val customName: String? = null,
    val brand: String? = null,
    val model: String? = null,
    val deviceCategory: String = "generic",
    val confidenceScore: Float = 0.0f,
    val ipAddress: String?,
    val networkIdentifier: String,
    val profileId: Int?,
    val overridePolicyId: Int?,
    val enabled: Boolean,
    val lastSeen: String?,
    val isOnline: Boolean = false,
    val presenceUpdatedAt: String? = null,
    val createdAt: String,
    val updatedAt: String
)
