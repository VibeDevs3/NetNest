package com.vibedevs3.netnest.data.auth.model

import com.vibedevs3.netnest.domain.auth.model.UserProfile
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Data Transfer Object representing parent profiles in Supabase PostgREST.
 */
@Serializable
data class SupabaseProfileDto(
    @SerialName("id") val id: String,
    @SerialName("email") val email: String? = null,
    @SerialName("display_name") val displayName: String? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("role") val role: String? = null,
    @SerialName("provider") val provider: String = "password",
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
) {
    fun toDomain(): UserProfile = UserProfile(
        id = id,
        email = email,
        displayName = displayName,
        avatarUrl = avatarUrl,
        role = role,
        provider = provider,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    companion object {
        fun fromDomain(profile: UserProfile): SupabaseProfileDto = SupabaseProfileDto(
            id = profile.id,
            email = profile.email,
            displayName = profile.displayName,
            avatarUrl = profile.avatarUrl,
            role = profile.role,
            provider = profile.provider,
            createdAt = profile.createdAt,
            updatedAt = profile.updatedAt
        )
    }
}
