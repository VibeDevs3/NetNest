package com.vibedevs3.netnest.domain.auth.usecase

import com.vibedevs3.netnest.domain.auth.model.CloudUser
import com.vibedevs3.netnest.domain.auth.model.PostAuthDestination
import com.vibedevs3.netnest.domain.auth.repository.UserProfileRepository
import javax.inject.Inject

/**
 * UseCase determining the correct post-authentication destination based on email verification
 * and persisted Supabase profile completeness.
 */
class DeterminePostAuthDestinationUseCase @Inject constructor(
    private val userProfileRepository: UserProfileRepository
) {
    /**
     * Evaluates [user] to determine where they should navigate next:
     * - Returns [PostAuthDestination.VerifyEmail] if the password user has not verified their email.
     * - Queries Supabase for the persisted user profile.
     * - Returns [PostAuthDestination.Dashboard] if the profile exists and [UserProfile.isProfileComplete] is true.
     * - Returns [PostAuthDestination.ProfileSetup] if the profile is missing or incomplete (missing name or family role).
     * - Returns [Result.failure] if fetching the profile from Supabase encounters a network or server error.
     */
    suspend operator fun invoke(user: CloudUser): Result<PostAuthDestination> {
        if (!user.isEmailVerified && user.provider == "password") {
            return Result.success(PostAuthDestination.VerifyEmail)
        }

        val profileResult = userProfileRepository.getProfile(user.uid)
        return profileResult.map { profile ->
            if (profile != null && profile.isProfileComplete) {
                PostAuthDestination.Dashboard
            } else {
                PostAuthDestination.ProfileSetup
            }
        }
    }
}
