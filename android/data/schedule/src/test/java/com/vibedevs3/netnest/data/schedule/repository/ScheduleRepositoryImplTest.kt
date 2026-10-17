package com.vibedevs3.netnest.data.schedule.repository

import app.cash.turbine.test
import com.vibedevs3.netnest.core.database.ScheduleDao
import com.vibedevs3.netnest.core.database.entity.ScheduleEntity
import com.vibedevs3.netnest.data.schedule.remote.ScheduleApi
import com.vibedevs3.netnest.data.schedule.remote.dto.ScheduleCreateDto
import com.vibedevs3.netnest.data.schedule.remote.dto.ScheduleResponseDto
import com.vibedevs3.netnest.data.schedule.remote.dto.ScheduleUpdateDto
import io.mockk.coEvery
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

class ScheduleRepositoryImplTest {

    private lateinit var scheduleApi: ScheduleApi
    private lateinit var scheduleDao: ScheduleDao
    private lateinit var repository: ScheduleRepositoryImpl

    private val testEntity1 = ScheduleEntity(
        id = 1,
        name = "Bedtime Downtime",
        policyId = 10,
        days = "0,1,2,3,4,5,6",
        startTime = "21:30",
        endTime = "07:00",
        timezone = "UTC",
        enabled = true,
        createdAt = 1000L,
        updatedAt = 1000L
    )

    private val testDto1 = ScheduleResponseDto(
        id = 1,
        name = "Bedtime Downtime",
        policyId = 10,
        days = "0,1,2,3,4,5,6",
        startTime = "21:30",
        endTime = "07:00",
        timezone = "UTC",
        enabled = true,
        createdAt = "2026-10-17T00:00:00Z",
        updatedAt = "2026-10-17T00:00:00Z"
    )

    @BeforeEach
    fun setUp() {
        scheduleApi = mockk(relaxed = true)
        scheduleDao = mockk(relaxed = true)
        repository = ScheduleRepositoryImpl(scheduleApi, scheduleDao)
    }

    @Test
    fun `observeSchedules maps Room entities to domain models`() = runTest {
        every { scheduleDao.observeSchedules() } returns flowOf(listOf(testEntity1))

        repository.observeSchedules().test {
            val schedules = awaitItem()
            assertEquals(1, schedules.size)
            assertEquals("Bedtime Downtime", schedules[0].name)
            assertEquals("21:30", schedules[0].startTime)
            assertEquals("07:00", schedules[0].endTime)
            assertTrue(schedules[0].isCrossMidnight)
            assertTrue(schedules[0].enabled)
            awaitComplete()
        }
    }

    @Test
    fun `observeSchedule maps single entity or null`() = runTest {
        every { scheduleDao.observeSchedule(1) } returns flowOf(testEntity1)
        every { scheduleDao.observeSchedule(99) } returns flowOf(null)

        repository.observeSchedule(1).test {
            val schedule = awaitItem()
            assertEquals(1, schedule?.id)
            assertEquals("Bedtime Downtime", schedule?.name)
            awaitComplete()
        }

        repository.observeSchedule(99).test {
            val schedule = awaitItem()
            assertNull(schedule)
            awaitComplete()
        }
    }

    @Test
    fun `syncSchedules fetches from API and inserts into Room`() = runTest {
        coEvery { scheduleApi.getSchedules(any(), any()) } returns listOf(testDto1)

        val result = repository.syncSchedules()

        assertTrue(result.isSuccess)
        verify(exactly = 1) { scheduleDao.upsertSchedules(any()) }
    }

    @Test
    fun `syncSchedules returns failure on network exception without wiping cache`() = runTest {
        coEvery { scheduleApi.getSchedules(any(), any()) } throws RuntimeException("Network error")

        val result = repository.syncSchedules()

        assertTrue(result.isFailure)
        verify(exactly = 0) { scheduleDao.upsertSchedules(any()) }
        verify(exactly = 0) { scheduleDao.clearSchedules() }
    }

    @Test
    fun `createSchedule calls API and inserts into Room on success`() = runTest {
        val createdDto = ScheduleResponseDto(
            id = 5,
            name = "Study Window",
            policyId = 2,
            days = "0,1,2,3,4",
            startTime = "08:30",
            endTime = "15:30",
            timezone = "UTC",
            enabled = true,
            createdAt = "2026-10-17T00:00:00Z",
            updatedAt = "2026-10-17T00:00:00Z"
        )
        coEvery { scheduleApi.createSchedule(any()) } returns createdDto

        val result = repository.createSchedule(
            name = "Study Window",
            policyId = 2,
            days = "0,1,2,3,4",
            startTime = "08:30",
            endTime = "15:30",
            timezone = "UTC",
            enabled = true
        )

        assertTrue(result.isSuccess)
        assertEquals(5, result.getOrNull()?.id)
        assertEquals("Study Window", result.getOrNull()?.name)
        verify(exactly = 1) { scheduleDao.upsertSchedule(any()) }
    }

    @Test
    fun `createSchedule returns failure when API throws`() = runTest {
        coEvery { scheduleApi.createSchedule(any()) } throws RuntimeException("Server error")

        val result = repository.createSchedule(
            name = "Study Window",
            policyId = 2,
            days = "0,1,2,3,4",
            startTime = "08:30",
            endTime = "15:30"
        )

        assertTrue(result.isFailure)
        verify(exactly = 0) { scheduleDao.upsertSchedule(any()) }
    }

    @Test
    fun `updateSchedule calls API and updates Room on success`() = runTest {
        val updatedDto = testDto1.copy(name = "Updated Bedtime", enabled = false)
        coEvery { scheduleApi.updateSchedule(1, any()) } returns updatedDto

        val result = repository.updateSchedule(
            id = 1,
            name = "Updated Bedtime",
            enabled = false
        )

        assertTrue(result.isSuccess)
        assertEquals("Updated Bedtime", result.getOrNull()?.name)
        assertEquals(false, result.getOrNull()?.enabled)
        verify(exactly = 1) { scheduleDao.upsertSchedule(any()) }
    }

    @Test
    fun `deleteSchedule calls API and deletes from Room on success`() = runTest {
        coEvery { scheduleApi.deleteSchedule(1) } returns Response.success(Unit)

        val result = repository.deleteSchedule(1)

        assertTrue(result.isSuccess)
        verify(exactly = 1) { scheduleDao.deleteSchedule(1) }
    }

    @Test
    fun `deleteSchedule returns failure when API returns error response`() = runTest {
        coEvery { scheduleApi.deleteSchedule(1) } returns Response.error(404, "".toResponseBody(null))

        val result = repository.deleteSchedule(1)

        assertTrue(result.isFailure)
        verify(exactly = 0) { scheduleDao.deleteSchedule(any()) }
    }

    @Test
    fun `toggleSchedule calls updateSchedule API and updates Room on success`() = runTest {
        val toggledDto = testDto1.copy(enabled = false)
        coEvery { scheduleApi.updateSchedule(1, any()) } returns toggledDto

        val result = repository.toggleSchedule(1, false)

        assertTrue(result.isSuccess)
        assertEquals(false, result.getOrNull()?.enabled)
        verify(exactly = 1) { scheduleDao.upsertSchedule(any()) }
    }

    @Test
    fun `pauseSchedule calls pauseSchedule API and updates Room on success`() = runTest {
        val pausedDto = testDto1.copy(pausedUntil = "2026-10-17T01:00:00Z")
        coEvery { scheduleApi.pauseSchedule(1, any()) } returns pausedDto

        val result = repository.pauseSchedule(1, 60)

        assertTrue(result.isSuccess)
        assertTrue(result.getOrNull()?.isPaused == true || result.getOrNull()?.pausedUntil != null)
        verify(exactly = 1) { scheduleDao.upsertSchedule(any()) }
    }

    @Test
    fun `resumeSchedule calls resumeSchedule API and clears pausedUntil in Room on success`() = runTest {
        val resumedDto = testDto1.copy(pausedUntil = null)
        coEvery { scheduleApi.resumeSchedule(1) } returns resumedDto

        val result = repository.resumeSchedule(1)

        assertTrue(result.isSuccess)
        assertNull(result.getOrNull()?.pausedUntil)
        verify(exactly = 1) { scheduleDao.upsertSchedule(any()) }
    }
}
