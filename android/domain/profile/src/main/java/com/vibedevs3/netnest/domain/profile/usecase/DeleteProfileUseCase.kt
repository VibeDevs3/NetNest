package com.vibedevs3.netnest.domain.profile.usecase

import com.vibedevs3.netnest.domain.profile.repository.ProfileRepository
import javax.inject.Inject

class DeleteProfileUseCase @Inject constructor(
    private val profileRepository: ProfileRepository
) {
    suspend operator fun invoke(id: Int): Result<Unit> {
        if (id <= 0) {
            return Result.failure(IllegalArgumentException("Invalid profile ID: $id"))
        }
        return profileRepository.deleteProfile(id)
    }
}
