package com.vibedevs3.netnest.domain.activity.repository

import com.vibedevs3.netnest.domain.activity.model.ActivityEvent
import com.vibedevs3.netnest.domain.activity.model.ActivitySummary
import com.vibedevs3.netnest.domain.activity.model.QueryAction
import com.vibedevs3.netnest.domain.activity.model.TrafficRange
import com.vibedevs3.netnest.domain.activity.model.TrafficSeries
import kotlinx.coroutines.flow.Flow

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

    /**
     * Observes the persisted traffic series for [range].
     *
     * The first emission comes from Room, so the chart paints before the network
     * responds and keeps its last truthful snapshot while offline.
     */
    fun observeTrafficSeries(range: TrafficRange): Flow<TrafficSeries?>

    /**
     * Fetches the traffic series for [range] from the box and persists it.
     *
     * On failure the previously persisted series is left untouched so the chart
     * can show it as cached data instead of silently emptying.
     */
    suspend fun refreshTrafficSeries(
        range: TrafficRange,
        timezone: String
    ): Result<TrafficSeries>
}

