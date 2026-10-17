package com.vibedevs3.netnest.data.schedule.repository

import com.vibedevs3.netnest.core.database.ScheduleDao
import com.vibedevs3.netnest.data.schedule.remote.ScheduleApi
import com.vibedevs3.netnest.data.schedule.remote.dto.ScheduleCreateDto
import com.vibedevs3.netnest.data.schedule.remote.dto.ScheduleUpdateDto
import com.vibedevs3.netnest.data.schedule.remote.dto.toDomain
import com.vibedevs3.netnest.domain.schedule.model.Schedule
import com.vibedevs3.netnest.domain.schedule.repository.ScheduleRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ScheduleRepositoryImpl @Inject constructor(
    private val scheduleApi: ScheduleApi,
    private val scheduleDao: ScheduleDao
) : ScheduleRepository {

    override fun observeSchedules(): Flow<List<Schedule>> {
        return scheduleDao.observeSchedules().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun observeSchedule(id: Int): Flow<Schedule?> {
        return scheduleDao.observeSchedule(id).map { it?.toDomain() }
    }

    override suspend fun syncSchedules(): Result<Unit> = withContext(Dispatchers.IO) {
        return@withContext try {
            val dtoList = scheduleApi.getSchedules()
            val entities = dtoList.map { it.toEntity() }
            scheduleDao.upsertSchedules(entities)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun createSchedule(
        name: String,
        policyId: Int,
        days: String,
        startTime: String,
        endTime: String,
        timezone: String,
        enabled: Boolean,
        targetProfileId: Int?,
        targetDeviceId: Int?
    ): Result<Schedule> = withContext(Dispatchers.IO) {
        return@withContext try {
            val request = ScheduleCreateDto(
                name = name,
                policyId = policyId,
                days = days,
                startTime = startTime,
                endTime = endTime,
                timezone = timezone,
                enabled = enabled,
                targetProfileId = targetProfileId,
                targetDeviceId = targetDeviceId
            )
            val dto = scheduleApi.createSchedule(request)
            scheduleDao.upsertSchedule(dto.toEntity())
            Result.success(dto.toDomain())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateSchedule(
        id: Int,
        name: String?,
        policyId: Int?,
        days: String?,
        startTime: String?,
        endTime: String?,
        timezone: String?,
        enabled: Boolean?,
        targetProfileId: Int?,
        targetDeviceId: Int?
    ): Result<Schedule> = withContext(Dispatchers.IO) {
        return@withContext try {
            val request = ScheduleUpdateDto(
                name = name,
                policyId = policyId,
                days = days,
                startTime = startTime,
                endTime = endTime,
                timezone = timezone,
                enabled = enabled,
                targetProfileId = targetProfileId,
                targetDeviceId = targetDeviceId
            )
            val dto = scheduleApi.updateSchedule(id, request)
            scheduleDao.upsertSchedule(dto.toEntity())
            Result.success(dto.toDomain())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteSchedule(id: Int): Result<Unit> = withContext(Dispatchers.IO) {
        return@withContext try {
            val response = scheduleApi.deleteSchedule(id)
            if (response.isSuccessful) {
                scheduleDao.deleteSchedule(id)
                Result.success(Unit)
            } else {
                Result.failure(Exception("Failed to delete schedule: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun toggleSchedule(id: Int, enabled: Boolean): Result<Schedule> = withContext(Dispatchers.IO) {
        return@withContext try {
            val request = ScheduleUpdateDto(enabled = enabled)
            val dto = scheduleApi.updateSchedule(id, request)
            scheduleDao.upsertSchedule(dto.toEntity())
            Result.success(dto.toDomain())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun pauseSchedule(id: Int, durationMinutes: Int): Result<Schedule> = withContext(Dispatchers.IO) {
        return@withContext try {
            val request = com.vibedevs3.netnest.data.schedule.remote.dto.SchedulePauseDto(durationMinutes = durationMinutes)
            val dto = scheduleApi.pauseSchedule(id, request)
            scheduleDao.upsertSchedule(dto.toEntity())
            Result.success(dto.toDomain())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun resumeSchedule(id: Int): Result<Schedule> = withContext(Dispatchers.IO) {
        return@withContext try {
            val dto = scheduleApi.resumeSchedule(id)
            scheduleDao.upsertSchedule(dto.toEntity())
            Result.success(dto.toDomain())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
