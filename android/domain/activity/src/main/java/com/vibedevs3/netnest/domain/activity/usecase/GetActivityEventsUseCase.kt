package com.vibedevs3.netnest.domain.activity.usecase

import com.vibedevs3.netnest.domain.activity.model.ActivityEvent
import com.vibedevs3.netnest.domain.activity.model.QueryAction
import com.vibedevs3.netnest.domain.activity.repository.ActivityRepository
import javax.inject.Inject

class GetActivityEventsUseCase @Inject constructor(
    private val repository: ActivityRepository
) {
    suspend operator fun invoke(
        skip: Int = 0,
        limit: Int = 100,
        deviceId: Long? = null,
        profileId: Long? = null,
        action: QueryAction? = null,
        category: String? = null,
        startTime: String? = null,
        endTime: String? = null
    ): Result<List<ActivityEvent>> {
        return repository.getActivityEvents(
            skip = skip,
            limit = limit,
            deviceId = deviceId,
            profileId = profileId,
            action = action,
            category = category,
            startTime = startTime,
            endTime = endTime
        )
    }

}
