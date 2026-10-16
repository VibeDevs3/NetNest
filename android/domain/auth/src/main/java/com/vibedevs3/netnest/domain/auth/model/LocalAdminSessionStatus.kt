package com.vibedevs3.netnest.domain.auth.model

/**
 * Represents the current session state of the local Box administrator.
 */
sealed interface LocalAdminSessionStatus {
    data object Unauthenticated : LocalAdminSessionStatus
    data class Authenticated(val admin: LocalAdminUser) : LocalAdminSessionStatus
}
