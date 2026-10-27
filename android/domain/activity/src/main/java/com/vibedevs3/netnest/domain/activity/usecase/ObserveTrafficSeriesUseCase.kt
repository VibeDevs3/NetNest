package com.vibedevs3.netnest.domain.activity.usecase

import com.vibedevs3.netnest.domain.activity.model.TrafficRange
import com.vibedevs3.netnest.domain.activity.model.TrafficSeries
import com.vibedevs3.netnest.domain.activity.repository.ActivityRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

/**
 * Streams the locally persisted traffic series for a dashboard window.
 */
class ObserveTrafficSeriesUseCase @Inject constructor(
    private val repository: ActivityRepository
) {
    operator fun invoke(range: TrafficRange): Flow<TrafficSeries?> =
        repository.observeTrafficSeries(range)
}
