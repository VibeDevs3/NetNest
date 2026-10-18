package com.vibedevs3.netnest.domain.activity.repository

import com.vibedevs3.netnest.domain.activity.model.ActivityEvent
import com.vibedevs3.netnest.domain.activity.model.ActivitySummary
import com.vibedevs3.netnest.domain.activity.model.QueryAction

interface ActivityRepository {
    suspend fun getActivityEvents(
        skip: Int = 0,
        limit: Int = 100,
        deviceId: Long? = null,
        profileId: Long? = null,
        action: QueryAction? = null,
        category: String? = null,
        startTime: String? = null,
        endTime: String? = null
    ): Result<List<ActivityEvent>>

    suspend fun getActivitySummary(
        deviceId: Long? = null,
        profileId: Long? = null,
        startTime: String? = null,
        endTime: String? = null
    ): Result<ActivitySummary>

    suspend fun clearActivity(
        deviceId: Long? = null,
        profileId: Long? = null,
        action: QueryAction? = null
    ): Result<Int>
}

