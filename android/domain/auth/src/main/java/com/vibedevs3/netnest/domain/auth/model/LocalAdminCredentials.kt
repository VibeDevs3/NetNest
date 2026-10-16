package com.vibedevs3.netnest.domain.auth.model

/**
 * Domain model holding credentials for NetNest Box administrator setup or login.
 */
data class LocalAdminCredentials(
    val username: String = "admin",
    val password: String
)
