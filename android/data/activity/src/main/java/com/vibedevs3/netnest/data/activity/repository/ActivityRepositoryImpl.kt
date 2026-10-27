package com.vibedevs3.netnest.data.activity.repository

import com.vibedevs3.netnest.core.database.TrafficDao
import com.vibedevs3.netnest.data.activity.remote.ActivityApi
import com.vibedevs3.netnest.data.activity.remote.toDomain
import com.vibedevs3.netnest.data.activity.remote.toDomainOrNull
import com.vibedevs3.netnest.domain.activity.model.ActivityEvent
import com.vibedevs3.netnest.domain.activity.model.ActivitySummary
import com.vibedevs3.netnest.domain.activity.model.QueryAction
import com.vibedevs3.netnest.domain.activity.model.TrafficRange
import com.vibedevs3.netnest.domain.activity.model.TrafficSeries
import com.vibedevs3.netnest.domain.activity.repository.ActivityRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

@Singleton
class ActivityRepositoryImpl @Inject constructor(
    private val activityApi: ActivityApi,
    private val trafficDao: TrafficDao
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

    override fun observeTrafficSeries(range: TrafficRange): Flow<TrafficSeries?> =
        combine(
            trafficDao.observeMeta(range.apiValue),
            trafficDao.observeBuckets(range.apiValue)
        ) { meta, buckets ->
            if (meta == null) {
                null
            } else {
                buildCachedSeries(
                    rangeApiValue = range.apiValue,
                    domainRange = range,
                    meta = meta,
                    buckets = buckets
                )
            }
        }.flowOn(Dispatchers.IO)

    override suspend fun refreshTrafficSeries(
        range: TrafficRange,
        timezone: String
    ): Result<TrafficSeries> = withContext(Dispatchers.IO) {
        return@withContext try {
            val dto = activityApi.getActivityTimeseries(
                range = range.apiValue,
                bucket = range.defaultBucket,
                timezone = timezone
            )

            // A response for a different window, or one with no buckets, is not
            // trustworthy; leave the previous snapshot untouched.
            if (!dto.isConsistentWith(range.apiValue)) {
                return@withContext Result.failure(
                    IllegalStateException(
                        "Unexpected timeseries response for range ${range.apiValue}"
                    )
                )
            }

            val series = dto.toDomainOrNull()
                ?: return@withContext Result.failure(
                    IllegalStateException("Traffic series could not be parsed")
                )

            trafficDao.replaceSeries(
                rangeKey = range.apiValue,
                buckets = series.buckets.map { it.toEntity(range.apiValue) },
                meta = series.toMetaEntity()
            )
            Result.success(series)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
