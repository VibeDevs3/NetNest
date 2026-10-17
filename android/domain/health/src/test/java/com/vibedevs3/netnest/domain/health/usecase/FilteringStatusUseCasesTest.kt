package com.vibedevs3.netnest.domain.health.usecase

import com.vibedevs3.netnest.domain.health.model.BoxHealth
import com.vibedevs3.netnest.domain.health.repository.HealthRepository
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class FilteringStatusUseCasesTest {

    private class FakeHealthRepository(
        var filteringEnabledState: Boolean = true
    ) : HealthRepository {
        override suspend fun probeHealth(candidateBaseUrl: String): Result<BoxHealth> {
            return Result.success(
                BoxHealth("ok", "healthy", "healthy", "healthy", "healthy", filteringEnabledState)
            )
        }

        override suspend fun getFilteringStatus(): Result<Boolean> {
            return Result.success(filteringEnabledState)
        }

        override suspend fun setFilteringStatus(enabled: Boolean): Result<Boolean> {
            filteringEnabledState = enabled
            return Result.success(enabled)
        }
    }

    @Test
    fun `GetFilteringStatusUseCase returns current filtering status`() = runTest {
        val repo = FakeHealthRepository(filteringEnabledState = true)
        val useCase = GetFilteringStatusUseCase(repo)

        val result = useCase()
        assertTrue(result.isSuccess)
        assertEquals(true, result.getOrNull())
    }

    @Test
    fun `SetFilteringStatusUseCase updates filtering status`() = runTest {
        val repo = FakeHealthRepository(filteringEnabledState = true)
        val useCase = SetFilteringStatusUseCase(repo)

        val result = useCase(false)
        assertTrue(result.isSuccess)
        assertEquals(false, result.getOrNull())
        assertEquals(false, repo.filteringEnabledState)
    }
}
