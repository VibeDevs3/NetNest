package com.vibedevs3.netnest.domain.profile.usecase

import app.cash.turbine.test
import com.vibedevs3.netnest.domain.profile.model.Profile
import com.vibedevs3.netnest.domain.profile.repository.ProfileRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class ProfileUseCasesTest {

    private lateinit var repository: ProfileRepository

    private val testProfile1 = Profile(
        id = 1,
        name = "Alex",
        description = "Teen (Ages 13-17)",
        enabled = true,
        policyId = 10,
        createdAt = "2026-10-16T10:00:00Z",
        updatedAt = "2026-10-16T10:00:00Z"
    )

    private val testProfile2 = Profile(
        id = 2,
        name = "Emma",
        description = "Child (Ages 6-12)",
        enabled = true,
        policyId = null,
        createdAt = "2026-10-16T11:00:00Z",
        updatedAt = "2026-10-16T11:00:00Z"
    )

    @BeforeEach
    fun setUp() {
        repository = mockk()
    }

    @Test
    fun `ObserveProfilesUseCase emits profiles from repository`() = runTest {
        every { repository.observeProfiles() } returns flowOf(listOf(testProfile1, testProfile2))
        val useCase = ObserveProfilesUseCase(repository)

        useCase().test {
            val profiles = awaitItem()
            assertEquals(2, profiles.size)
            assertEquals("Alex", profiles[0].name)
            assertEquals("Emma", profiles[1].name)
            awaitComplete()
        }
    }

    @Test
    fun `ObserveProfileUseCase emits single profile by id`() = runTest {
        every { repository.observeProfile(1) } returns flowOf(testProfile1)
        val useCase = ObserveProfileUseCase(repository)

        useCase(1).test {
            val profile = awaitItem()
            assertEquals(1, profile?.id)
            assertEquals("Alex", profile?.name)
            awaitComplete()
        }
    }

    @Test
    fun `SyncProfilesUseCase delegates to repository`() = runTest {
        coEvery { repository.syncProfiles() } returns Result.success(Unit)
        val useCase = SyncProfilesUseCase(repository)

        val result = useCase()
        assertTrue(result.isSuccess)
        coVerify(exactly = 1) { repository.syncProfiles() }
    }

    @Test
    fun `CreateProfileUseCase succeeds with valid trimmed name`() = runTest {
        coEvery { repository.createProfile("Leo", "Kids", true, null) } returns Result.success(testProfile1.copy(name = "Leo"))
        val useCase = CreateProfileUseCase(repository)

        val result = useCase("  Leo  ", " Kids ", true, null)
        assertTrue(result.isSuccess)
        assertEquals("Leo", result.getOrNull()?.name)
        coVerify(exactly = 1) { repository.createProfile("Leo", "Kids", true, null) }
    }

    @Test
    fun `CreateProfileUseCase fails when name is blank`() = runTest {
        val useCase = CreateProfileUseCase(repository)

        val result = useCase("   ", "Description", true, null)
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
        coVerify(exactly = 0) { repository.createProfile(any(), any(), any(), any()) }
    }

    @Test
    fun `UpdateProfileUseCase succeeds with valid id and arguments`() = runTest {
        coEvery { repository.updateProfile(1, "Alex Updated", null, false, null) } returns Result.success(testProfile1.copy(name = "Alex Updated", enabled = false))
        val useCase = UpdateProfileUseCase(repository)

        val result = useCase(1, " Alex Updated ", null, false, null)
        assertTrue(result.isSuccess)
        assertEquals("Alex Updated", result.getOrNull()?.name)
        coVerify(exactly = 1) { repository.updateProfile(1, "Alex Updated", null, false, null) }
    }

    @Test
    fun `UpdateProfileUseCase fails when id is non-positive`() = runTest {
        val useCase = UpdateProfileUseCase(repository)

        val result = useCase(0, "New Name")
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
        coVerify(exactly = 0) { repository.updateProfile(any(), any(), any(), any(), any()) }
    }

    @Test
    fun `DeleteProfileUseCase succeeds with valid id`() = runTest {
        coEvery { repository.deleteProfile(1) } returns Result.success(Unit)
        val useCase = DeleteProfileUseCase(repository)

        val result = useCase(1)
        assertTrue(result.isSuccess)
        coVerify(exactly = 1) { repository.deleteProfile(1) }
    }

    @Test
    fun `DeleteProfileUseCase fails when id is non-positive`() = runTest {
        val useCase = DeleteProfileUseCase(repository)

        val result = useCase(-5)
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
        coVerify(exactly = 0) { repository.deleteProfile(any()) }
    }
}
