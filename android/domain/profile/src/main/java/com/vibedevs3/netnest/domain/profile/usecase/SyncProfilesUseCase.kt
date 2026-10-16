package com.vibedevs3.netnest.domain.profile.usecase

import com.vibedevs3.netnest.domain.profile.repository.ProfileRepository
import javax.inject.Inject

class SyncProfilesUseCase @Inject constructor(
    private val profileRepository: ProfileRepository
) {
    suspend operator fun invoke(): Result<Unit> {
        return profileRepository.syncProfiles()
    }
}
