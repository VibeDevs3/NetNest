package com.vibedevs3.netnest.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "policy_rules",
    foreignKeys = [
        ForeignKey(
            entity = PolicyEntity::class,
            parentColumns = ["id"],
            childColumns = ["policyId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["policyId"])]
)
data class PolicyRuleEntity(
    @PrimaryKey
    val id: Int,
    val policyId: Int,
    val type: String,
    val target: String,
    val action: String,
    val enabled: Boolean,
    val createdAt: String
)
