package com.vibedevs3.netnest.domain.auth.usecase

import com.vibedevs3.netnest.domain.auth.repository.AuthRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class LogoutLocalAdminUseCaseTest {

    private lateinit var authRepository: AuthRepository
    private lateinit var useCase: LogoutLocalAdminUseCase

    @BeforeEach
    fun setUp() {
        authRepository = mockk(relaxed = true)
        useCase = LogoutLocalAdminUseCase(authRepository)
    }

    @Test
    fun `invoke calls logout on repository and returns success`() = runTest {
        val result = useCase()

        assertTrue(result.isSuccess)
        coVerify(exactly = 1) { authRepository.logout() }
    }

    @Test
    fun `invoke handles exceptions gracefully and returns failure`() = runTest {
        coEvery { authRepository.logout() } throws RuntimeException("Error clearing tokens")

        val result = useCase()

        assertTrue(result.isFailure)
        coVerify(exactly = 1) { authRepository.logout() }
    }
}
