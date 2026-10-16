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

class CheckBoxInitializedUseCaseTest {

    private lateinit var authRepository: AuthRepository
    private lateinit var useCase: CheckBoxInitializedUseCase

    @BeforeEach
    fun setUp() {
        authRepository = mockk()
        useCase = CheckBoxInitializedUseCase(authRepository)
    }

    @Test
    fun `invoke delegates to repository isInitialized and returns success true`() = runTest {
        coEvery { authRepository.isInitialized() } returns Result.success(true)

        val result = useCase()

        assertTrue(result.isSuccess)
        assertEquals(true, result.getOrNull())
        coVerify(exactly = 1) { authRepository.isInitialized() }
    }

    @Test
    fun `invoke delegates to repository isInitialized and returns success false`() = runTest {
        coEvery { authRepository.isInitialized() } returns Result.success(false)

        val result = useCase()

        assertTrue(result.isSuccess)
        assertEquals(false, result.getOrNull())
        coVerify(exactly = 1) { authRepository.isInitialized() }
    }

    @Test
    fun `invoke propagates failure when repository fails`() = runTest {
        val exception = RuntimeException("Network error")
        coEvery { authRepository.isInitialized() } returns Result.failure(exception)

        val result = useCase()

        assertTrue(result.isFailure)
        assertEquals(exception, result.exceptionOrNull())
    }
}
