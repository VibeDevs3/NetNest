package com.vibedevs3.netnest.domain.health.repository

import com.vibedevs3.netnest.domain.health.model.DiscoveredBox
import kotlinx.coroutines.flow.Flow

sealed interface DiscoveryState {
    data object Idle : DiscoveryState
    data object Scanning : DiscoveryState
    data class Results(val boxes: List<DiscoveredBox>) : DiscoveryState
    data class Error(val message: String) : DiscoveryState
}

interface BoxDiscoveryRepository {
    fun discoverBoxes(): Flow<DiscoveryState>
}
