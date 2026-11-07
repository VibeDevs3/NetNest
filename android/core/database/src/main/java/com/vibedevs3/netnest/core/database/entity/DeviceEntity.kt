package com.vibedevs3.netnest.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "devices")
data class DeviceEntity(
    @PrimaryKey
    val id: Int,
    val name: String,
    val customName: String? = null,
    val brand: String? = null,
    val model: String? = null,
    val deviceCategory: String = "generic",
    val confidenceScore: Float = 0.0f,
    val ipAddress: String?,
    val networkIdentifier: String,
    val profileId: Int?,
    val overridePolicyId: Int?,
    val enabled: Boolean,
    val lastSeen: String?,
    @ColumnInfo(defaultValue = "0")
    val isOnline: Boolean = false,
    val presenceUpdatedAt: String? = null,
    val createdAt: String,
    val updatedAt: String
)
