package com.vibedevs3.netnest.domain.auth.usecase

import com.vibedevs3.netnest.domain.auth.model.UserProfile
import com.vibedevs3.netnest.domain.auth.repository.UserProfileRepository
import javax.inject.Inject

/**
 * UseCase to retrieve a parent [UserProfile] by user ID from Supabase PostgreSQL.
 * Returns `Result.success(null)` when the profile is missing (HTTP 200 OK with empty array).
 */
class GetUserProfileUseCase @Inject constructor(
    private val userProfileRepository: UserProfileRepository
) {
    suspend operator fun invoke(userId: String): Result<UserProfile?> {
        return userProfileRepository.getProfile(userId)
    }
}
