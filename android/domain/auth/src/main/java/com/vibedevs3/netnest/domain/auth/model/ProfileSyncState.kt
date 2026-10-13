package com.vibedevs3.netnest.domain.auth.model

/**
 * Honest representation of parent user profile synchronization with Supabase PostgreSQL.
 * Decoupled from core Firebase authentication status to prevent false claims of persistence.
 */
sealed interface ProfileSyncState {
    data object NotStarted : ProfileSyncState
    data object InProgress : ProfileSyncState
    data class Synced(val profile: UserProfile) : ProfileSyncState
    data class Failed(val error: Throwable, val canRetry: Boolean = true) : ProfileSyncState
}
