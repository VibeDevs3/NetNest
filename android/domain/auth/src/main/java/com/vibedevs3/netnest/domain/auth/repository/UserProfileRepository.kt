package com.vibedevs3.netnest.domain.auth.repository

import com.vibedevs3.netnest.domain.auth.model.UserProfile

/**
 * Domain repository contract for parent user profile operations in Supabase PostgreSQL.
 */
interface UserProfileRepository {
    /**
     * Retrieves the parent profile for [userId].
     * Returns `Result.success(null)` if the profile does not exist (HTTP 200 OK with empty array).
     */
    suspend fun getProfile(userId: String): Result<UserProfile?>

    /**
     * Upserts the parent [profile] into Supabase using primary-key conflict resolution.
     * Returns the persisted representation.
     */
    suspend fun syncProfile(profile: UserProfile): Result<UserProfile>
}
