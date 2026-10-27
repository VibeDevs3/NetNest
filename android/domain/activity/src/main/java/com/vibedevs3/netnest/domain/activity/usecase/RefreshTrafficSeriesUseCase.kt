package com.vibedevs3.netnest.domain.activity.usecase

import com.vibedevs3.netnest.domain.activity.model.TrafficRange
import com.vibedevs3.netnest.domain.activity.model.TrafficSeries
import com.vibedevs3.netnest.domain.activity.repository.ActivityRepository
import javax.inject.Inject

/**
 * Refreshes the traffic series from the box and persists it locally.
 */
class RefreshTrafficSeriesUseCase @Inject constructor(
    private val repository: ActivityRepository
) {
    suspend operator fun invoke(
        range: TrafficRange,
        timezone: String
    ): Result<TrafficSeries> = repository.refreshTrafficSeries(range, timezone)
}
