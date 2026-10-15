package com.vibedevs3.netnest.domain.auth.usecase

import com.vibedevs3.netnest.domain.auth.model.CloudUser
import com.vibedevs3.netnest.domain.auth.model.PostAuthDestination
import com.vibedevs3.netnest.domain.auth.model.UserProfile
import com.vibedevs3.netnest.domain.auth.repository.UserProfileRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class DeterminePostAuthDestinationUseCaseTest {

    private lateinit var userProfileRepository: UserProfileRepository
    private lateinit var useCase: DeterminePostAuthDestinationUseCase

    private val unverifiedPasswordUser = CloudUser(
        uid = "uid-unverified",
        email = "unverified@example.com",
        displayName = "Unverified User",
        isEmailVerified = false,
        provider = "password"
    )

    private val verifiedPasswordUser = CloudUser(
        uid = "uid-verified",
        email = "verified@example.com",
        displayName = "Verified User",
        isEmailVerified = true,
        provider = "password"
    )

    private val googleUser = CloudUser(
        uid = "uid-google",
        email = "google@example.com",
        displayName = "Google User",
        isEmailVerified = true,
        provider = "google"
    )

    @BeforeEach
    fun setUp() {
        userProfileRepository = mockk()
        useCase = DeterminePostAuthDestinationUseCase(userProfileRepository)
    }

    @Test
    fun `unverified password user routes to VerifyEmail without repository call`() = runTest {
        val result = useCase(unverifiedPasswordUser)

        assertTrue(result.isSuccess)
        assertEquals(PostAuthDestination.VerifyEmail, result.getOrNull())
        coVerify(exactly = 0) { userProfileRepository.getProfile(any()) }
    }

    @Test
    fun `verified user with no existing profile row in Supabase routes to ProfileSetup`() = runTest {
        coEvery { userProfileRepository.getProfile("uid-verified") } returns Result.success(null)

        val result = useCase(verifiedPasswordUser)

        assertTrue(result.isSuccess)
        assertEquals(PostAuthDestination.ProfileSetup, result.getOrNull())
        coVerify(exactly = 1) { userProfileRepository.getProfile("uid-verified") }
    }

    @Test
    fun `verified user with profile but missing family role routes to ProfileSetup`() = runTest {
        val profileWithoutRole = UserProfile(
            id = "uid-verified",
            email = "verified@example.com",
            displayName = "Verified User",
            avatarUrl = null,
            role = null,
            provider = "password"
        )
        coEvery { userProfileRepository.getProfile("uid-verified") } returns Result.success(profileWithoutRole)

        val result = useCase(verifiedPasswordUser)

        assertTrue(result.isSuccess)
        assertEquals(PostAuthDestination.ProfileSetup, result.getOrNull())
    }

    @Test
    fun `verified user with profile but invalid family role routes to ProfileSetup`() = runTest {
        val profileWithInvalidRole = UserProfile(
            id = "uid-verified",
            email = "verified@example.com",
            displayName = "Verified User",
            avatarUrl = null,
            role = "invalid_unknown_role",
            provider = "password"
        )
        coEvery { userProfileRepository.getProfile("uid-verified") } returns Result.success(profileWithInvalidRole)

        val result = useCase(verifiedPasswordUser)

        assertTrue(result.isSuccess)
        assertEquals(PostAuthDestination.ProfileSetup, result.getOrNull())
    }

    @Test
    fun `verified user with profile but blank display name routes to ProfileSetup`() = runTest {
        val profileWithBlankName = UserProfile(
            id = "uid-verified",
            email = "verified@example.com",
            displayName = "   ",
            avatarUrl = null,
            role = "father",
            provider = "password"
        )
        coEvery { userProfileRepository.getProfile("uid-verified") } returns Result.success(profileWithBlankName)

        val result = useCase(verifiedPasswordUser)

        assertTrue(result.isSuccess)
        assertEquals(PostAuthDestination.ProfileSetup, result.getOrNull())
    }

    @Test
    fun `verified user with complete profile routes to Dashboard`() = runTest {
        val completeProfile = UserProfile(
            id = "uid-verified",
            email = "verified@example.com",
            displayName = "Verified User",
            avatarUrl = null,
            role = "mother",
            provider = "password"
        )
        coEvery { userProfileRepository.getProfile("uid-verified") } returns Result.success(completeProfile)

        val result = useCase(verifiedPasswordUser)

        assertTrue(result.isSuccess)
        assertEquals(PostAuthDestination.Dashboard, result.getOrNull())
    }

    @Test
    fun `google user first time with no profile in Supabase routes to ProfileSetup`() = runTest {
        coEvery { userProfileRepository.getProfile("uid-google") } returns Result.success(null)

        val result = useCase(googleUser)

        assertTrue(result.isSuccess)
        assertEquals(PostAuthDestination.ProfileSetup, result.getOrNull())
        coVerify(exactly = 1) { userProfileRepository.getProfile("uid-google") }
    }

    @Test
    fun `google user with incomplete profile (null role) routes to ProfileSetup`() = runTest {
        val incompleteGoogleProfile = UserProfile(
            id = "uid-google",
            email = "google@example.com",
            displayName = "Google User",
            avatarUrl = null,
            role = null,
            provider = "google"
        )
        coEvery { userProfileRepository.getProfile("uid-google") } returns Result.success(incompleteGoogleProfile)

        val result = useCase(googleUser)

        assertTrue(result.isSuccess)
        assertEquals(PostAuthDestination.ProfileSetup, result.getOrNull())
    }

    @Test
    fun `returning google user with complete profile routes to Dashboard`() = runTest {
        val completeGoogleProfile = UserProfile(
            id = "uid-google",
            email = "google@example.com",
            displayName = "Google User",
            avatarUrl = "https://example.com/avatar.jpg",
            role = "father",
            provider = "google"
        )
        coEvery { userProfileRepository.getProfile("uid-google") } returns Result.success(completeGoogleProfile)

        val result = useCase(googleUser)

        assertTrue(result.isSuccess)
        assertEquals(PostAuthDestination.Dashboard, result.getOrNull())
    }

    @Test
    fun `repository failure returns Result failure with original cause`() = runTest {
        val error = RuntimeException("Supabase network timeout")
        coEvery { userProfileRepository.getProfile("uid-google") } returns Result.failure(error)

        val result = useCase(googleUser)

        assertTrue(result.isFailure)
        assertEquals(error, result.exceptionOrNull())
    }
}
