package com.vibedevs3.netnest.data.profile.repository

import app.cash.turbine.test
import com.vibedevs3.netnest.core.database.DeviceDao
import com.vibedevs3.netnest.core.database.ProfileDao
import com.vibedevs3.netnest.core.database.entity.ProfileEntity
import com.vibedevs3.netnest.data.profile.remote.ProfileApi
import com.vibedevs3.netnest.data.profile.remote.ProfileCreateRequest
import com.vibedevs3.netnest.data.profile.remote.ProfileDto
import com.vibedevs3.netnest.data.profile.remote.ProfileUpdateRequest
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import retrofit2.Response

class ProfileRepositoryImplTest {

    private lateinit var profileApi: ProfileApi
    private lateinit var profileDao: ProfileDao
    private lateinit var deviceDao: DeviceDao
    private lateinit var repository: ProfileRepositoryImpl

    private val testEntity1 = ProfileEntity(
        id = 1,
        name = "Alex",
        description = "Teen",
        enabled = true,
        policyId = 10,
        createdAt = "2026-10-16T10:00:00Z",
        updatedAt = "2026-10-16T10:00:00Z"
    )

    private val testDto1 = ProfileDto(
        id = 1,
        name = "Alex",
        description = "Teen",
        enabled = true,
        policyId = 10,
        createdAt = "2026-10-16T10:00:00Z",
        updatedAt = "2026-10-16T10:00:00Z"
    )

    @BeforeEach
    fun setUp() {
        profileApi = mockk(relaxed = true)
        profileDao = mockk(relaxed = true)
        deviceDao = mockk(relaxed = true)
        repository = ProfileRepositoryImpl(profileApi, profileDao, deviceDao)
    }

    @Test
    fun `observeProfiles maps Room entities to domain models`() = runTest {
        every { profileDao.observeAll() } returns flowOf(listOf(testEntity1))

        repository.observeProfiles().test {
            val profiles = awaitItem()
            assertEquals(1, profiles.size)
            assertEquals("Alex", profiles[0].name)
            assertEquals("Teen", profiles[0].description)
            assertTrue(profiles[0].enabled)
            awaitComplete()
        }
    }

    @Test
    fun `observeProfile maps single entity or null`() = runTest {
        every { profileDao.observeById(1) } returns flowOf(testEntity1)
        every { profileDao.observeById(99) } returns flowOf(null)

        repository.observeProfile(1).test {
            val profile = awaitItem()
            assertEquals(1, profile?.id)
            assertEquals("Alex", profile?.name)
            awaitComplete()
        }

        repository.observeProfile(99).test {
            val profile = awaitItem()
            assertNull(profile)
            awaitComplete()
        }
    }

    @Test
    fun `syncProfiles fetches from API and inserts into Room`() = runTest {
        coEvery { profileApi.getProfiles(any(), any()) } returns listOf(testDto1)

        val result = repository.syncProfiles()

        assertTrue(result.isSuccess)
        verify(exactly = 1) { profileDao.insertAll(listOf(testEntity1)) }
    }

    @Test
    fun `syncProfiles returns failure on API exception without wiping Room`() = runTest {
        coEvery { profileApi.getProfiles(any(), any()) } throws RuntimeException("Network error")

        val result = repository.syncProfiles()

        assertTrue(result.isFailure)
        verify(exactly = 0) { profileDao.insertAll(any()) }
        verify(exactly = 0) { profileDao.clearAll() }
    }

    @Test
    fun `createProfile calls API and inserts into Room on success`() = runTest {
        val request = ProfileCreateRequest("Leo", "Child", true, null)
        val createdDto = ProfileDto(3, "Leo", "Child", true, null, "now", "now")
        coEvery { profileApi.createProfile(request) } returns createdDto

        val result = repository.createProfile("Leo", "Child", true, null)

        assertTrue(result.isSuccess)
        assertEquals(3, result.getOrNull()?.id)
        assertEquals("Leo", result.getOrNull()?.name)
        verify(exactly = 1) { profileDao.insert(createdDto.toEntity()) }
    }

    @Test
    fun `createProfile returns failure when API throws`() = runTest {
        coEvery { profileApi.createProfile(any()) } throws RuntimeException("Server error")

        val result = repository.createProfile("Leo", "Child", true, null)

        assertTrue(result.isFailure)
        verify(exactly = 0) { profileDao.insert(any()) }
    }

    @Test
    fun `updateProfile calls API and updates Room on success`() = runTest {
        val updatedDto = testDto1.copy(name = "Alex Senior", enabled = false)
        coEvery { profileApi.updateProfile(1, any()) } returns updatedDto

        val result = repository.updateProfile(1, "Alex Senior", null, false, null)

        assertTrue(result.isSuccess)
        assertEquals("Alex Senior", result.getOrNull()?.name)
        assertEquals(false, result.getOrNull()?.enabled)
        verify(exactly = 1) { profileDao.insert(updatedDto.toEntity()) }
    }

    @Test
    fun `updateProfile returns failure when API fails`() = runTest {
        coEvery { profileApi.updateProfile(any(), any()) } throws RuntimeException("404 Not Found")

        val result = repository.updateProfile(1, "Name")

        assertTrue(result.isFailure)
        verify(exactly = 0) { profileDao.insert(any()) }
    }

    @Test
    fun `deleteProfile calls API and deletes from Room on success`() = runTest {
        coEvery { profileApi.deleteProfile(1) } returns Response.success(Unit)

        val result = repository.deleteProfile(1)

        assertTrue(result.isSuccess)
        verify(exactly = 1) { profileDao.deleteById(1) }
        verify(exactly = 1) { deviceDao.unassignProfile(1) }
    }

    @Test
    fun `deleteProfile returns failure when API returns error response`() = runTest {
        coEvery { profileApi.deleteProfile(1) } returns Response.error(404, "".toResponseBody(null))

        val result = repository.deleteProfile(1)

        assertTrue(result.isFailure)
        verify(exactly = 0) { profileDao.deleteById(any()) }
        verify(exactly = 0) { deviceDao.unassignProfile(any()) }
    }
}
