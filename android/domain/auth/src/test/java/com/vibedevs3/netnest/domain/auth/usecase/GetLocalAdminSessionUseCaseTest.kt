package com.vibedevs3.netnest.domain.auth.usecase

import com.vibedevs3.netnest.domain.auth.exception.UnauthorizedException
import com.vibedevs3.netnest.domain.auth.model.LocalAdminSessionStatus
import com.vibedevs3.netnest.domain.auth.model.LocalAdminUser
import com.vibedevs3.netnest.domain.auth.repository.AuthRepository
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class GetLocalAdminSessionUseCaseTest {

    private lateinit var authRepository: AuthRepository
    private lateinit var useCase: GetLocalAdminSessionUseCase

    @BeforeEach
    fun setUp() {
        authRepository = mockk(relaxed = true)
        useCase = GetLocalAdminSessionUseCase(authRepository)
    }

    @Test
    fun `invoke returns sessionStatus flow from repository`() = runTest {
        val adminUser = LocalAdminUser(id = 1, username = "admin")
        val expectedStates = listOf(
            LocalAdminSessionStatus.Unauthenticated,
            LocalAdminSessionStatus.Authenticated(adminUser)
        )
        every { authRepository.sessionStatus } returns flowOf(
            LocalAdminSessionStatus.Unauthenticated,
            LocalAdminSessionStatus.Authenticated(adminUser)
        )

        val emissions = useCase().toList()

        assertEquals(expectedStates, emissions)
    }

    @Test
    fun `validateSession forwards to getCurrentAdmin and returns success`() = runTest {
        val adminUser = LocalAdminUser(id = 1, username = "admin")
        coEvery { authRepository.getCurrentAdmin() } returns Result.success(adminUser)

        val result = useCase.validateSession()

        assertTrue(result.isSuccess)
        assertEquals(adminUser, result.getOrNull())
    }

    @Test
    fun `validateSession propagates UnauthorizedException when token invalid`() = runTest {
        coEvery { authRepository.getCurrentAdmin() } returns Result.failure(UnauthorizedException())

        val result = useCase.validateSession()

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is UnauthorizedException)
    }
}
