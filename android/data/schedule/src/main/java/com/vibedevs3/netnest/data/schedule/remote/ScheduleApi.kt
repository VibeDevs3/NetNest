package com.vibedevs3.netnest.data.schedule.remote

import com.vibedevs3.netnest.data.schedule.remote.dto.ScheduleCreateDto
import com.vibedevs3.netnest.data.schedule.remote.dto.SchedulePauseDto
import com.vibedevs3.netnest.data.schedule.remote.dto.ScheduleResponseDto
import com.vibedevs3.netnest.data.schedule.remote.dto.ScheduleUpdateDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface ScheduleApi {
    @GET("schedules")
    suspend fun getSchedules(
        @Query("skip") skip: Int = 0,
        @Query("limit") limit: Int = 100
    ): List<ScheduleResponseDto>

    @POST("schedules")
    suspend fun createSchedule(
        @Body request: ScheduleCreateDto
    ): ScheduleResponseDto

    @GET("schedules/{id}")
    suspend fun getSchedule(
        @Path("id") id: Int
    ): ScheduleResponseDto

    @PUT("schedules/{id}")
    suspend fun updateSchedule(
        @Path("id") id: Int,
        @Body request: ScheduleUpdateDto
    ): ScheduleResponseDto

    @DELETE("schedules/{id}")
    suspend fun deleteSchedule(
        @Path("id") id: Int
    ): Response<Unit>

    @POST("schedules/{id}/pause")
    suspend fun pauseSchedule(
        @Path("id") id: Int,
        @Body request: SchedulePauseDto
    ): ScheduleResponseDto

    @POST("schedules/{id}/resume")
    suspend fun resumeSchedule(
        @Path("id") id: Int
    ): ScheduleResponseDto
}
