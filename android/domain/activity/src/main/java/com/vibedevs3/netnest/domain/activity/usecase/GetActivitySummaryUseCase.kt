package com.vibedevs3.netnest.domain.activity.usecase

import com.vibedevs3.netnest.domain.activity.model.ActivitySummary
import com.vibedevs3.netnest.domain.activity.repository.ActivityRepository
import javax.inject.Inject

class GetActivitySummaryUseCase @Inject constructor(
    private val repository: ActivityRepository
) {
    suspend operator fun invoke(
        deviceId: Long? = null,
        profileId: Long? = null,
        startTime: String? = null,
        endTime: String? = null
    ): Result<ActivitySummary> {
        return repository.getActivitySummary(
            deviceId = deviceId,
            profileId = profileId,
            startTime = startTime,
            endTime = endTime
        )
    }

}
