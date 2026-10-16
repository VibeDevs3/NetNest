package com.vibedevs3.netnest.data.policy.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PolicyRuleDto(
    @SerialName("id") val id: Int,
    @SerialName("policy_id") val policyId: Int,
    @SerialName("type") val type: String,
    @SerialName("target") val target: String,
    @SerialName("action") val action: String,
    @SerialName("enabled") val enabled: Boolean = true,
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class PolicyDto(
    @SerialName("id") val id: Int,
    @SerialName("name") val name: String,
    @SerialName("safe_search_enabled") val safeSearchEnabled: Boolean = false,
    @SerialName("safe_browsing_enabled") val safeBrowsingEnabled: Boolean = false,
    @SerialName("parental_control_enabled") val parentalControlEnabled: Boolean = false,
    @SerialName("enabled") val enabled: Boolean = true,
    @SerialName("rules") val rules: List<PolicyRuleDto> = emptyList(),
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
)

@Serializable
data class RuleCreateDto(
    @SerialName("type") val type: String,
    @SerialName("target") val target: String,
    @SerialName("action") val action: String,
    @SerialName("enabled") val enabled: Boolean = true
)

@Serializable
data class PolicyCreateDto(
    @SerialName("name") val name: String,
    @SerialName("safe_search_enabled") val safeSearchEnabled: Boolean = false,
    @SerialName("safe_browsing_enabled") val safeBrowsingEnabled: Boolean = false,
    @SerialName("parental_control_enabled") val parentalControlEnabled: Boolean = false,
    @SerialName("enabled") val enabled: Boolean = true,
    @SerialName("rules") val rules: List<RuleCreateDto>? = null
)

@Serializable
data class PolicyUpdateDto(
    @SerialName("name") val name: String? = null,
    @SerialName("safe_search_enabled") val safeSearchEnabled: Boolean? = null,
    @SerialName("safe_browsing_enabled") val safeBrowsingEnabled: Boolean? = null,
    @SerialName("parental_control_enabled") val parentalControlEnabled: Boolean? = null,
    @SerialName("enabled") val enabled: Boolean? = null
)
