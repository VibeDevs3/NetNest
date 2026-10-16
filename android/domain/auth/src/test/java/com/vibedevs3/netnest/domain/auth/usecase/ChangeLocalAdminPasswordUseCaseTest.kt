package com.vibedevs3.netnest.domain.auth.usecase

import com.vibedevs3.netnest.domain.auth.repository.AuthRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class ChangeLocalAdminPasswordUseCaseTest {

    private lateinit var authRepository: AuthRepository
    private lateinit var useCase: ChangeLocalAdminPasswordUseCase

    @BeforeEach
    fun setUp() {
        authRepository = mockk(relaxed = true)
        useCase = ChangeLocalAdminPasswordUseCase(authRepository)
    }

    @Test
    fun `invoke with blank current password returns failure without calling repository`() = runTest {
        val result = useCase("   ", "newValidPassword123")

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
        coVerify(exactly = 0) { authRepository.changePassword(any(), any()) }
    }

    @Test
    fun `invoke with new password shorter than 8 characters returns failure without calling repository`() = runTest {
        val result = useCase("currentPass", "short")

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
        coVerify(exactly = 0) { authRepository.changePassword(any(), any()) }
    }

    @Test
    fun `invoke with valid passwords calls repository changePassword and returns success`() = runTest {
        coEvery { authRepository.changePassword("currentPass", "newValidPassword123") } returns Result.success(Unit)

        val result = useCase("currentPass", "newValidPassword123")

        assertTrue(result.isSuccess)
        coVerify(exactly = 1) { authRepository.changePassword("currentPass", "newValidPassword123") }
    }

    @Test
    fun `invoke propagates failure when repository changePassword fails`() = runTest {
        val exception = RuntimeException("Auth failed")
        coEvery { authRepository.changePassword("currentPass", "newValidPassword123") } returns Result.failure(exception)

        val result = useCase("currentPass", "newValidPassword123")

        assertTrue(result.isFailure)
        assertEquals(exception, result.exceptionOrNull())
    }
}
