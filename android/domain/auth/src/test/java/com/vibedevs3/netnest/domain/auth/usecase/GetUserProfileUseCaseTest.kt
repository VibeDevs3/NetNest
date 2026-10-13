package com.vibedevs3.netnest.domain.auth.usecase

import com.vibedevs3.netnest.domain.auth.model.UserProfile
import com.vibedevs3.netnest.domain.auth.repository.UserProfileRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class GetUserProfileUseCaseTest {

    private lateinit var userProfileRepository: UserProfileRepository
    private lateinit var useCase: GetUserProfileUseCase

    @BeforeEach
    fun setUp() {
        userProfileRepository = mockk()
        useCase = GetUserProfileUseCase(userProfileRepository)
    }

    @Test
    fun `invoke returns existing UserProfile on success`() = runTest {
        val expected = UserProfile(
            id = "test-uid",
            email = "user@test.com",
            displayName = "Test User",
            avatarUrl = null,
            provider = "password"
        )
        coEvery { userProfileRepository.getProfile("test-uid") } returns Result.success(expected)

        val result = useCase("test-uid")

        assertTrue(result.isSuccess)
        assertEquals(expected, result.getOrNull())
        coVerify(exactly = 1) { userProfileRepository.getProfile("test-uid") }
    }

    @Test
    fun `invoke returns null when profile does not exist`() = runTest {
        coEvery { userProfileRepository.getProfile("missing-uid") } returns Result.success(null)

        val result = useCase("missing-uid")

        assertTrue(result.isSuccess)
        assertNull(result.getOrNull())
    }

    @Test
    fun `invoke returns failure when repository fails`() = runTest {
        val error = RuntimeException("Connection reset")
        coEvery { userProfileRepository.getProfile("err-uid") } returns Result.failure(error)

        val result = useCase("err-uid")

        assertTrue(result.isFailure)
        assertEquals(error, result.exceptionOrNull())
    }
}
