package com.vibedevs3.netnest.domain.profile.usecase

import com.vibedevs3.netnest.domain.profile.model.Profile
import com.vibedevs3.netnest.domain.profile.repository.ProfileRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveProfileUseCase @Inject constructor(
    private val profileRepository: ProfileRepository
) {
    operator fun invoke(id: Int): Flow<Profile?> {
        return profileRepository.observeProfile(id)
    }
}
