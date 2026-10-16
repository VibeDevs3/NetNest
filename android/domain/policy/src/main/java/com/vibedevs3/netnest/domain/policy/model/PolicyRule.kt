package com.vibedevs3.netnest.domain.policy.model

data class PolicyRule(
    val id: Int,
    val policyId: Int,
    val type: String, // "DOMAIN", "CATEGORY"
    val target: String,
    val action: String, // "BLOCK", "ALLOW"
    val enabled: Boolean = true,
    val createdAt: String? = null
)
