package com.vibedevs3.netnest.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room persistence entity for scheduled internet downtime or policy windows.
 *
 * @property id Unique identifier of the schedule.
 * @property name User-friendly schedule name (e.g., "Bedtime Downtime").
 * @property policyId The ID of the policy enforced by this schedule.
 * @property days Comma-separated active days of week ("0,1,2,3,4,5,6" where 0=Monday).
 * @property startTime Local start time formatted as "HH:mm:ss" or "HH:mm".
 * @property endTime Local end time formatted as "HH:mm:ss" or "HH:mm".
 * @property timezone IANA timezone ID (e.g., "Asia/Dhaka", "UTC").
 * @property enabled Whether the schedule is actively enforced.
 * @property createdAt Timestamp in milliseconds when created.
 * @property updatedAt Timestamp in milliseconds when last modified.
 */
@Entity(tableName = "schedules")
data class ScheduleEntity(
    @PrimaryKey
    val id: Int,
    val name: String,
    val policyId: Int,
    val days: String,
    val startTime: String,
    val endTime: String,
    val timezone: String,
    val enabled: Boolean,
    val pausedUntil: Long? = null,
    val createdAt: Long,
    val updatedAt: Long
)
