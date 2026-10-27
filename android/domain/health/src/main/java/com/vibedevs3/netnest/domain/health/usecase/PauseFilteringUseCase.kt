package com.vibedevs3.netnest.domain.health.usecase

import com.vibedevs3.netnest.domain.health.model.FilteringState
import com.vibedevs3.netnest.domain.health.repository.HealthRepository
import javax.inject.Inject

/**
 * Requests a server-authoritative filtering pause.
 *
 * The box persists the expiry, so protection returns even if the app dies. The
 * client must therefore never treat the pause as local state.
 */
class PauseFilteringUseCase @Inject constructor(
    private val healthRepository: HealthRepository
) {
    suspend operator fun invoke(durationMinutes: Int): Result<FilteringState> {
        if (durationMinutes !in MIN_DURATION_MINUTES..MAX_DURATION_MINUTES) {
            return Result.failure(
                IllegalArgumentException(
                    "durationMinutes must be between $MIN_DURATION_MINUTES and $MAX_DURATION_MINUTES"
                )
            )
        }
        return healthRepository.pauseFiltering(durationMinutes)
    }

    companion object {
        const val MIN_DURATION_MINUTES: Int = 1
        const val MAX_DURATION_MINUTES: Int = 1440
    }
}
