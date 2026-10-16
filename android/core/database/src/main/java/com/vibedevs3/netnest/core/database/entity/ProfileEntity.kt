package com.vibedevs3.netnest.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey
    val id: Int,
    val name: String,
    val description: String?,
    val enabled: Boolean,
    val policyId: Int?,
    val createdAt: String,
    val updatedAt: String
)
