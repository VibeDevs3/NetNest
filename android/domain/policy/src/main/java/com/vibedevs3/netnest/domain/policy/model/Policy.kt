package com.vibedevs3.netnest.domain.policy.model

data class Policy(
    val id: Int,
    val name: String,
    val safeSearchEnabled: Boolean = false,
    val safeBrowsingEnabled: Boolean = false,
    val parentalControlEnabled: Boolean = false,
    val enabled: Boolean = true,
    val rules: List<PolicyRule> = emptyList(),
    val createdAt: String? = null,
    val updatedAt: String? = null
)
