package com.vibedevs3.netnest.domain.profile.usecase

import com.vibedevs3.netnest.domain.profile.model.Profile
import com.vibedevs3.netnest.domain.profile.repository.ProfileRepository
import javax.inject.Inject

class UpdateProfileUseCase @Inject constructor(
    private val profileRepository: ProfileRepository
) {
    suspend operator fun invoke(
        id: Int,
        name: String? = null,
        description: String? = null,
        enabled: Boolean? = null,
        policyId: Int? = null
    ): Result<Profile> {
        if (id <= 0) {
            return Result.failure(IllegalArgumentException("Invalid profile ID: $id"))
        }
        val trimmedName = name?.trim()
        if (trimmedName != null && trimmedName.isBlank()) {
            return Result.failure(IllegalArgumentException("Profile name cannot be blank"))
        }
        return profileRepository.updateProfile(
            id = id,
            name = trimmedName,
            description = description?.trim(),
            enabled = enabled,
            policyId = policyId
        )
    }
}
