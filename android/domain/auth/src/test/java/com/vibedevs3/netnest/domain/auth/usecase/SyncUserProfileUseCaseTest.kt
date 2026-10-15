package com.vibedevs3.netnest.domain.auth.usecase

import com.vibedevs3.netnest.domain.auth.model.CloudUser
import com.vibedevs3.netnest.domain.auth.model.UserProfile
import com.vibedevs3.netnest.domain.auth.repository.UserProfileRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class SyncUserProfileUseCaseTest {

    private lateinit var userProfileRepository: UserProfileRepository
    private lateinit var useCase: SyncUserProfileUseCase

    @BeforeEach
    fun setUp() {
        userProfileRepository = mockk()
        useCase = SyncUserProfileUseCase(userProfileRepository)
    }

    @Test
    fun `invoke maps Google user with avatar correctly and syncs profile`() = runTest {
        val user = CloudUser(
            uid = "google-uid-123",
            email = "parent@google.com",
            displayName = "Parent Google",
            avatarUrl = "https://lh3.googleusercontent.com/photo.jpg",
            provider = "google"
        )
        val profileSlot = slot<UserProfile>()
        val expectedProfile = UserProfile(
            id = "google-uid-123",
            email = "parent@google.com",
            displayName = "Parent Google",
            avatarUrl = "https://lh3.googleusercontent.com/photo.jpg",
            provider = "google"
        )
        coEvery { userProfileRepository.syncProfile(capture(profileSlot)) } returns Result.success(expectedProfile)

        val result = useCase(user)

        assertTrue(result.isSuccess)
        assertEquals(expectedProfile, result.getOrNull())
        val captured = profileSlot.captured
        assertEquals("google-uid-123", captured.id)
        assertEquals("parent@google.com", captured.email)
        assertEquals("Parent Google", captured.displayName)
        assertEquals("https://lh3.googleusercontent.com/photo.jpg", captured.avatarUrl)
        assertEquals("google", captured.provider)
    }

    @Test
    fun `invoke maps Email password user without avatar and derives displayName from email`() = runTest {
        val user = CloudUser(
            uid = "email-uid-456",
            email = "parent@example.com",
            displayName = null,
            avatarUrl = null
        )
        val profileSlot = slot<UserProfile>()
        val expectedProfile = UserProfile(
            id = "email-uid-456",
            email = "parent@example.com",
            displayName = "parent",
            avatarUrl = null,
            provider = "password"
        )
        coEvery { userProfileRepository.syncProfile(capture(profileSlot)) } returns Result.success(expectedProfile)

        val result = useCase(user)

        assertTrue(result.isSuccess)
        val captured = profileSlot.captured
        assertEquals("email-uid-456", captured.id)
        assertEquals("parent@example.com", captured.email)
        assertEquals("parent", captured.displayName)
        assertEquals(null, captured.avatarUrl)
        assertEquals("password", captured.provider)
    }

    @Test
    fun `invoke with explicit provider override respects specified provider`() = runTest {
        val user = CloudUser(
            uid = "custom-uid",
            email = "custom@example.com",
            displayName = "Custom Name",
            avatarUrl = "https://example.com/avatar.png"
        )
        val profileSlot = slot<UserProfile>()
        coEvery { userProfileRepository.syncProfile(capture(profileSlot)) } returns Result.success(mockk())

        useCase(user, provider = "password")

        assertEquals("password", profileSlot.captured.provider)
    }

    @Test
    fun `invoke returns failure when repository returns failure`() = runTest {
        val user = CloudUser(
            uid = "err-uid",
            email = "err@example.com",
            displayName = "Err User"
        )
        val exception = RuntimeException("Network timeout")
        coEvery { userProfileRepository.syncProfile(any()) } returns Result.failure(exception)

        val result = useCase(user)

        assertTrue(result.isFailure)
        assertEquals(exception, result.exceptionOrNull())
    }

    @Test
    fun `invoke with email user having an avatar retains password provider`() = runTest {
        val user = CloudUser(
            uid = "email-uid-avatar",
            email = "parent@example.com",
            displayName = "Parent Name",
            avatarUrl = "https://supabase/avatars/user.webp",
            provider = "password"
        )
        val profileSlot = slot<UserProfile>()
        coEvery { userProfileRepository.syncProfile(capture(profileSlot)) } returns Result.success(mockk())

        useCase(user)

        assertEquals("password", profileSlot.captured.provider)
    }

    @Test
    fun `invoke with clearAvatar=true resolves avatarUrl as null even when user has avatarUrl`() = runTest {
        val user = CloudUser(
            uid = "google-uid-clear",
            email = "parent@google.com",
            displayName = "Parent Google",
            avatarUrl = "https://lh3.googleusercontent.com/photo.jpg",
            provider = "google"
        )
        val profileSlot = slot<UserProfile>()
        coEvery { userProfileRepository.syncProfile(capture(profileSlot)) } returns Result.success(mockk())

        useCase(user, clearAvatar = true)

        assertNull(profileSlot.captured.avatarUrl)
    }
}
