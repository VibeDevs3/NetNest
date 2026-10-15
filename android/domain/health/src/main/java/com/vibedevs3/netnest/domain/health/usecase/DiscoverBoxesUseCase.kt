package com.vibedevs3.netnest.domain.health.usecase

import com.vibedevs3.netnest.domain.health.repository.BoxDiscoveryRepository
import com.vibedevs3.netnest.domain.health.repository.DiscoveryState
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class DiscoverBoxesUseCase @Inject constructor(
    private val boxDiscoveryRepository: BoxDiscoveryRepository
) {
    operator fun invoke(): Flow<DiscoveryState> = boxDiscoveryRepository.discoverBoxes()
}
