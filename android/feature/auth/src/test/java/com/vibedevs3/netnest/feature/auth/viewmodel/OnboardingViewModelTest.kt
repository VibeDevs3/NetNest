package com.vibedevs3.netnest.feature.auth.viewmodel

import app.cash.turbine.test
import com.vibedevs3.netnest.domain.auth.repository.AppSettingsRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {

    private lateinit var viewModel: OnboardingViewModel
    private val appSettingsRepository: AppSettingsRepository = mockk()
    private val testDispatcher = StandardTestDispatcher()

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        viewModel = OnboardingViewModel(appSettingsRepository)
    }

    @AfterEach
    fun teardown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `completeOnboarding success emits NavigateToAuth event and resets isSaving`() = runTest {
        coEvery { appSettingsRepository.setOnboardingCompleted(true) } returns Result.success(Unit)

        viewModel.navigationEvents.test {
            viewModel.uiState.test {
                assertEquals(OnboardingUiState(), awaitItem())

                viewModel.completeOnboarding()

                assertEquals(OnboardingUiState(isSaving = true), awaitItem())
                assertEquals(OnboardingUiState(isSaving = false), awaitItem())
            }

            assertEquals(OnboardingNavigationEvent.NavigateToAuth, awaitItem())
        }

        coVerify(exactly = 1) { appSettingsRepository.setOnboardingCompleted(true) }
    }

    @Test
    fun `completeOnboarding failure sets errorMessage and does not emit navigation event`() = runTest {
        val ioException = IOException("Failed to write to disk")
        coEvery { appSettingsRepository.setOnboardingCompleted(true) } returns Result.failure(ioException)

        viewModel.navigationEvents.test {
            viewModel.uiState.test {
                assertEquals(OnboardingUiState(), awaitItem())

                viewModel.completeOnboarding()

                assertEquals(OnboardingUiState(isSaving = true), awaitItem())
                assertEquals(
                    OnboardingUiState(isSaving = false, errorMessage = "Failed to write to disk"),
                    awaitItem()
                )
            }

            expectNoEvents()
        }

        coVerify(exactly = 1) { appSettingsRepository.setOnboardingCompleted(true) }
    }

    @Test
    fun `completeOnboarding while already saving ignores duplicate call`() = runTest {
        coEvery { appSettingsRepository.setOnboardingCompleted(true) } coAnswers {
            Result.success(Unit)
        }

        viewModel.completeOnboarding()
        viewModel.completeOnboarding() // duplicate call

        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) { appSettingsRepository.setOnboardingCompleted(true) }
    }

    @Test
    fun `dismissError clears error message`() = runTest {
        coEvery { appSettingsRepository.setOnboardingCompleted(true) } returns Result.failure(IOException("Disk error"))

        viewModel.completeOnboarding()
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("Disk error", viewModel.uiState.value.errorMessage)

        viewModel.dismissError()

        assertNull(viewModel.uiState.value.errorMessage)
    }
}
