package com.vibedevs3.netnest.domain.auth.model

/**
 * Domain representation of a parent user profile stored in Supabase PostgreSQL.
 *
 * @property id The canonical Firebase UID of the parent user.
 * @property email The user's primary email address (nullable for arbitrary providers).
 * @property displayName The user's display name or username.
 * @property avatarUrl URL string pointing to user's profile image or avatar.
 * @property provider The identity provider tag ('password', 'google').
 * @property createdAt Universal ISO-8601 instant when the profile was created in Supabase.
 * @property updatedAt Universal ISO-8601 instant when the profile was last updated in Supabase.
 */
data class UserProfile(
    val id: String,
    val email: String?,
    val displayName: String?,
    val avatarUrl: String?,
    val role: String? = null,
    val provider: String = "password",
    val createdAt: String? = null,
    val updatedAt: String? = null
) {
    val familyRole: FamilyRole?
        get() = FamilyRole.fromStorageKey(role)

    val isProfileComplete: Boolean
        get() = !displayName.isNullOrBlank() && familyRole != null
}
