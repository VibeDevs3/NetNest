package com.vibedevs3.netnest.domain.activity.usecase

import com.vibedevs3.netnest.domain.activity.model.QueryAction
import com.vibedevs3.netnest.domain.activity.repository.ActivityRepository
import javax.inject.Inject

class ClearActivityUseCase @Inject constructor(
    private val repository: ActivityRepository
) {
    suspend operator fun invoke(
        deviceId: Long? = null,
        profileId: Long? = null,
        action: QueryAction? = null
    ): Result<Int> {
        return repository.clearActivity(
            deviceId = deviceId,
            profileId = profileId,
            action = action
        )
    }
}
