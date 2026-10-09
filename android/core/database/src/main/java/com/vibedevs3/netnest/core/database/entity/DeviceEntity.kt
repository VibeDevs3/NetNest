package com.vibedevs3.netnest.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "devices")
data class DeviceEntity(
    @PrimaryKey
    val id: Int,
    val name: String,
    val ipAddress: String?,
    val networkIdentifier: String,
    val profileId: Int?,
    val overridePolicyId: Int?,
    val enabled: Boolean,
    val lastSeen: String?,
    val createdAt: String,
    val updatedAt: String
)
