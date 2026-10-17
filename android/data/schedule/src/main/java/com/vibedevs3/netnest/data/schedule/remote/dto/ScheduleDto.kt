package com.vibedevs3.netnest.data.schedule.remote.dto

import com.vibedevs3.netnest.core.database.entity.ScheduleEntity
import com.vibedevs3.netnest.domain.schedule.model.Schedule
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.format.DateTimeFormatter

@Serializable
data class ScheduleResponseDto(
    @SerialName("id")
    val id: Int,
    @SerialName("name")
    val name: String,
    @SerialName("policy_id")
    val policyId: Int,
    @SerialName("days")
    val days: String,
    @SerialName("start_time")
    val startTime: String,
    @SerialName("end_time")
    val endTime: String,
    @SerialName("timezone")
    val timezone: String = "UTC",
    @SerialName("enabled")
    val enabled: Boolean = true,
    @SerialName("paused_until")
    val pausedUntil: String? = null,
    @SerialName("created_at")
    val createdAt: String? = null,
    @SerialName("updated_at")
    val updatedAt: String? = null
) {
    fun toEntity(): ScheduleEntity {
        val createdMillis = parseIsoToMillis(createdAt)
        val updatedMillis = parseIsoToMillis(updatedAt)
        val pausedUntilMillis = if (pausedUntil != null) parseIsoToMillis(pausedUntil) else null
        return ScheduleEntity(
            id = id,
            name = name,
            policyId = policyId,
            days = days,
            startTime = startTime,
            endTime = endTime,
            timezone = timezone,
            enabled = enabled,
            pausedUntil = pausedUntilMillis,
            createdAt = createdMillis,
            updatedAt = updatedMillis
        )
    }

    fun toDomain(): Schedule {
        val pausedUntilMillis = if (pausedUntil != null) parseIsoToMillis(pausedUntil) else null
        return Schedule(
            id = id,
            name = name,
            policyId = policyId,
            days = days,
            startTime = startTime,
            endTime = endTime,
            timezone = timezone,
            enabled = enabled,
            pausedUntil = pausedUntilMillis,
            createdAt = parseIsoToMillis(createdAt),
            updatedAt = parseIsoToMillis(updatedAt)
        )
    }

    private fun parseIsoToMillis(isoString: String?): Long {
        if (isoString == null) return System.currentTimeMillis()
        return try {
            Instant.from(DateTimeFormatter.ISO_DATE_TIME.parse(isoString)).toEpochMilli()
        } catch (_: Exception) {
            System.currentTimeMillis()
        }
    }
}

@Serializable
data class ScheduleCreateDto(
    @SerialName("name")
    val name: String,
    @SerialName("policy_id")
    val policyId: Int,
    @SerialName("days")
    val days: String,
    @SerialName("start_time")
    val startTime: String,
    @SerialName("end_time")
    val endTime: String,
    @SerialName("timezone")
    val timezone: String = "UTC",
    @SerialName("enabled")
    val enabled: Boolean = true,
    @SerialName("target_profile_id")
    val targetProfileId: Int? = null,
    @SerialName("target_device_id")
    val targetDeviceId: Int? = null
)

@Serializable
data class ScheduleUpdateDto(
    @SerialName("name")
    val name: String? = null,
    @SerialName("policy_id")
    val policyId: Int? = null,
    @SerialName("days")
    val days: String? = null,
    @SerialName("start_time")
    val startTime: String? = null,
    @SerialName("end_time")
    val endTime: String? = null,
    @SerialName("timezone")
    val timezone: String? = null,
    @SerialName("enabled")
    val enabled: Boolean? = null,
    @SerialName("paused_until")
    val pausedUntil: String? = null,
    @SerialName("target_profile_id")
    val targetProfileId: Int? = null,
    @SerialName("target_device_id")
    val targetDeviceId: Int? = null
)

@Serializable
data class SchedulePauseDto(
    @SerialName("duration_minutes")
    val durationMinutes: Int
)

fun ScheduleEntity.toDomain() = Schedule(
    id = id,
    name = name,
    policyId = policyId,
    days = days,
    startTime = startTime,
    endTime = endTime,
    timezone = timezone,
    enabled = enabled,
    pausedUntil = pausedUntil,
    createdAt = createdAt,
    updatedAt = updatedAt
)
