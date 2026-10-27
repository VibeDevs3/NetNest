package com.vibedevs3.netnest.data.activity.remote

import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Query

interface ActivityApi {
    @GET("activity")
    suspend fun getActivity(
        @Query("skip") skip: Int? = 0,
        @Query("limit") limit: Int? = 100,
        @Query("device_id") deviceId: Long? = null,
        @Query("profile_id") profileId: Long? = null,
        @Query("action") action: String? = null,
        @Query("category") category: String? = null,
        @Query("start_time") startTime: String? = null,
        @Query("end_time") endTime: String? = null
    ): List<ActivityEventResponseDto>

    @GET("activity/summary")
    suspend fun getActivitySummary(
        @Query("device_id") deviceId: Long? = null,
        @Query("profile_id") profileId: Long? = null,
        @Query("start_time") startTime: String? = null,
        @Query("end_time") endTime: String? = null
    ): ActivitySummaryResponseDto

    @GET("activity/timeseries")
    suspend fun getActivityTimeseries(
        @Query("range") range: String,
        @Query("bucket") bucket: String,
        @Query("tz") timezone: String
    ): ActivityTimeseriesResponseDto

    @DELETE("activity")
    suspend fun clearActivity(
        @Query("device_id") deviceId: Long? = null,
        @Query("profile_id") profileId: Long? = null,
        @Query("action") action: String? = null
    ): ActivityClearResponseDto
}

