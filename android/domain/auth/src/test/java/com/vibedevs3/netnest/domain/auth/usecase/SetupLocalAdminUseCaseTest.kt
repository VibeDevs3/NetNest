package com.vibedevs3.netnest.domain.auth.usecase

import com.vibedevs3.netnest.domain.auth.exception.AdminAlreadyExistsException
import com.vibedevs3.netnest.domain.auth.model.LocalAdminCredentials
import com.vibedevs3.netnest.domain.auth.model.LocalAdminUser
import com.vibedevs3.netnest.domain.auth.repository.AuthRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class SetupLocalAdminUseCaseTest {

    private lateinit var authRepository: AuthRepository
    private lateinit var useCase: SetupLocalAdminUseCase

    @BeforeEach
    fun setUp() {
        authRepository = mockk(relaxed = true)
        useCase = SetupLocalAdminUseCase(authRepository)
    }

    @Test
    fun `invoke with blank username returns failure without invoking repository`() = runTest {
        val result = useCase(LocalAdminCredentials(username = "   ", password = "validPassword123"))

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
        coVerify(exactly = 0) { authRepository.setup(any()) }
    }

    @Test
    fun `invoke with password shorter than 8 characters returns failure`() = runTest {
        val result = useCase(LocalAdminCredentials(username = "admin", password = "short"))

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
        coVerify(exactly = 0) { authRepository.setup(any()) }
    }

    @Test
    fun `invoke with valid credentials calls setup and logs in immediately on success`() = runTest {
        val credentials = LocalAdminCredentials(username = "admin", password = "strongPassword123")
        val createdAdmin = LocalAdminUser(id = 1, username = "admin")

        coEvery { authRepository.setup(credentials) } returns Result.success(createdAdmin)
        coEvery { authRepository.login(credentials) } returns Result.success(Unit)

        val result = useCase(credentials)

        assertTrue(result.isSuccess)
        assertEquals(createdAdmin, result.getOrNull())
        coVerify(exactly = 1) { authRepository.setup(credentials) }
        coVerify(exactly = 1) { authRepository.login(credentials) }
    }

    @Test
    fun `invoke propagates failure when setup fails (e g admin already exists)`() = runTest {
        val credentials = LocalAdminCredentials(username = "admin", password = "strongPassword123")
        coEvery { authRepository.setup(credentials) } returns Result.failure(AdminAlreadyExistsException())

        val result = useCase(credentials)

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is AdminAlreadyExistsException)
        coVerify(exactly = 1) { authRepository.setup(credentials) }
        coVerify(exactly = 0) { authRepository.login(any<LocalAdminCredentials>()) }
    }
}
