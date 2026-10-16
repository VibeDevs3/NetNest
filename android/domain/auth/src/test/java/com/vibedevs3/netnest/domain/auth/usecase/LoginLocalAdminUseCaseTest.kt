package com.vibedevs3.netnest.domain.auth.usecase

import com.vibedevs3.netnest.domain.auth.exception.InvalidCredentialsException
import com.vibedevs3.netnest.domain.auth.exception.RateLimitedException
import com.vibedevs3.netnest.domain.auth.model.LocalAdminCredentials
import com.vibedevs3.netnest.domain.auth.repository.AuthRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class LoginLocalAdminUseCaseTest {

    private lateinit var authRepository: AuthRepository
    private lateinit var useCase: LoginLocalAdminUseCase

    @BeforeEach
    fun setUp() {
        authRepository = mockk(relaxed = true)
        useCase = LoginLocalAdminUseCase(authRepository)
    }

    @Test
    fun `invoke with blank username returns failure`() = runTest {
        val result = useCase(LocalAdminCredentials(username = "   ", password = "password"))

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
        coVerify(exactly = 0) { authRepository.login(any<LocalAdminCredentials>()) }
    }

    @Test
    fun `invoke with blank password returns failure`() = runTest {
        val result = useCase(LocalAdminCredentials(username = "admin", password = "  "))

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
        coVerify(exactly = 0) { authRepository.login(any<LocalAdminCredentials>()) }
    }

    @Test
    fun `invoke with valid credentials forwards to repository and returns success`() = runTest {
        val credentials = LocalAdminCredentials(username = "admin", password = "password123")
        coEvery { authRepository.login(credentials) } returns Result.success(Unit)

        val result = useCase(credentials)

        assertTrue(result.isSuccess)
        coVerify(exactly = 1) { authRepository.login(credentials) }
    }

    @Test
    fun `invoke with invalid credentials returns InvalidCredentialsException`() = runTest {
        val credentials = LocalAdminCredentials(username = "admin", password = "wrong_password")
        coEvery { authRepository.login(credentials) } returns Result.failure(InvalidCredentialsException())

        val result = useCase(credentials)

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is InvalidCredentialsException)
        coVerify(exactly = 1) { authRepository.login(credentials) }
    }

    @Test
    fun `invoke when rate-limited returns RateLimitedException`() = runTest {
        val credentials = LocalAdminCredentials(username = "admin", password = "password123")
        coEvery { authRepository.login(credentials) } returns Result.failure(RateLimitedException())

        val result = useCase(credentials)

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is RateLimitedException)
        coVerify(exactly = 1) { authRepository.login(credentials) }
    }
}
