package com.vibedevs3.netnest.data.activity.repository

import com.vibedevs3.netnest.data.activity.remote.ActivityApi
import com.vibedevs3.netnest.data.activity.remote.toDomain
import com.vibedevs3.netnest.domain.activity.model.ActivityEvent
import com.vibedevs3.netnest.domain.activity.model.ActivitySummary
import com.vibedevs3.netnest.domain.activity.model.QueryAction
import com.vibedevs3.netnest.domain.activity.repository.ActivityRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ActivityRepositoryImpl @Inject constructor(
    private val activityApi: ActivityApi
) : ActivityRepository {

    override suspend fun getActivityEvents(
        skip: Int,
        limit: Int,
        deviceId: Long?,
        profileId: Long?,
        action: QueryAction?,
        category: String?,
        startTime: String?,
        endTime: String?
    ): Result<List<ActivityEvent>> = withContext(Dispatchers.IO) {
        return@withContext try {
            val actionString = when (action) {
                QueryAction.ALLOW -> "ALLOW"
                QueryAction.BLOCK -> "BLOCK"
                null -> null
            }
            val dtoList = activityApi.getActivity(
                skip = skip,
                limit = limit,
                deviceId = deviceId,
                profileId = profileId,
                action = actionString,
                category = category,
                startTime = startTime,
                endTime = endTime
            )
            Result.success(dtoList.map { it.toDomain() })
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getActivitySummary(
        deviceId: Long?,
        profileId: Long?,
        startTime: String?,
        endTime: String?
    ): Result<ActivitySummary> = withContext(Dispatchers.IO) {
        return@withContext try {
            val dto = activityApi.getActivitySummary(
                deviceId = deviceId,
                profileId = profileId,
                startTime = startTime,
                endTime = endTime
            )
            Result.success(dto.toDomain())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun clearActivity(
        deviceId: Long?,
        profileId: Long?,
        action: QueryAction?
    ): Result<Int> = withContext(Dispatchers.IO) {
        return@withContext try {
            val actionString = when (action) {
                QueryAction.ALLOW -> "ALLOW"
                QueryAction.BLOCK -> "BLOCK"
                null -> null
            }
            val res = activityApi.clearActivity(
                deviceId = deviceId,
                profileId = profileId,
                action = actionString
            )
            Result.success(res.deletedCount)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

