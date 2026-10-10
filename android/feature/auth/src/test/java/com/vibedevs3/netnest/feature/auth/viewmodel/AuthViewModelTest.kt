package com.vibedevs3.netnest.feature.auth.viewmodel

import app.cash.turbine.test
import com.vibedevs3.netnest.domain.auth.model.CloudUser
import com.vibedevs3.netnest.domain.auth.repository.CloudAuthRepository
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

    private lateinit var viewModel: AuthViewModel
    private val cloudAuthRepository: CloudAuthRepository = mockk()
    private val testDispatcher = StandardTestDispatcher()

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        coEvery { cloudAuthRepository.currentUser } returns flowOf(null)
        viewModel = AuthViewModel(cloudAuthRepository)
    }

    @AfterEach
    fun teardown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `signInWithEmail success updates state to isSuccess`() = runTest {
        val user = CloudUser("uid", "test@example.com", "Test")
        coEvery { cloudAuthRepository.signInWithEmail("test@example.com", "password") } returns Result.success(user)

        viewModel.uiState.test {
            assertEquals(AuthUiState(), awaitItem())

            viewModel.signInWithEmail("test@example.com", "password")

            assertEquals(AuthUiState(isLoading = true), awaitItem())
            assertEquals(AuthUiState(isLoading = false, isSuccess = true), awaitItem())
        }
    }

    @Test
    fun `signInWithEmail failure updates state with error`() = runTest {
        coEvery { cloudAuthRepository.signInWithEmail("test@example.com", "wrong") } returns Result.failure(Exception("Invalid credentials"))

        viewModel.uiState.test {
            assertEquals(AuthUiState(), awaitItem())

            viewModel.signInWithEmail("test@example.com", "wrong")

            assertEquals(AuthUiState(isLoading = true), awaitItem())
            assertEquals(AuthUiState(isLoading = false, error = "Invalid credentials"), awaitItem())
        }
    }
}
