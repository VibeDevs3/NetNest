package com.vibedevs3.netnest.domain.profile.usecase

import com.vibedevs3.netnest.domain.profile.model.Profile
import com.vibedevs3.netnest.domain.profile.repository.ProfileRepository
import javax.inject.Inject

class CreateProfileUseCase @Inject constructor(
    private val profileRepository: ProfileRepository
) {
    suspend operator fun invoke(
        name: String,
        description: String? = null,
        enabled: Boolean = true,
        policyId: Int? = null
    ): Result<Profile> {
        val trimmedName = name.trim()
        if (trimmedName.isBlank()) {
            return Result.failure(IllegalArgumentException("Profile name cannot be blank"))
        }
        return profileRepository.createProfile(
            name = trimmedName,
            description = description?.trim()?.ifBlank { null },
            enabled = enabled,
            policyId = policyId
        )
    }
}
