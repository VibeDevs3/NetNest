package com.vibedevs3.netnest.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "policies")
data class PolicyEntity(
    @PrimaryKey
    val id: Int,
    val name: String,
    val safeSearchEnabled: Boolean,
    val safeBrowsingEnabled: Boolean,
    val parentalControlEnabled: Boolean,
    val enabled: Boolean,
    val createdAt: String,
    val updatedAt: String
)
