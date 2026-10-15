package com.vibedevs3.netnest.domain.auth.usecase

import com.vibedevs3.netnest.domain.auth.model.CloudUser
import com.vibedevs3.netnest.domain.auth.model.UserProfile
import com.vibedevs3.netnest.domain.auth.repository.UserProfileRepository
import javax.inject.Inject

/**
 * UseCase responsible for synchronizing a [CloudUser]'s profile into Supabase PostgreSQL.
 * Maps domain [CloudUser] attributes into a [UserProfile] and invokes [UserProfileRepository.syncProfile].
 */
class SyncUserProfileUseCase @Inject constructor(
    private val userProfileRepository: UserProfileRepository
) {
    suspend operator fun invoke(
        user: CloudUser,
        provider: String? = null,
        avatarUrl: String? = null,
        role: String? = null
    ): Result<UserProfile> {
        val inferredProvider = provider ?: user.provider
        val profile = UserProfile(
            id = user.uid,
            email = user.email,
            displayName = user.displayName ?: user.email?.substringBefore('@'),
            avatarUrl = avatarUrl ?: user.avatarUrl,
            role = role,
            provider = inferredProvider
        )
        return userProfileRepository.syncProfile(profile)
    }
}
