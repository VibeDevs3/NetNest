package com.vibedevs3.netnest.feature.policies

import com.vibedevs3.netnest.domain.policy.model.Policy
import com.vibedevs3.netnest.domain.policy.model.PolicyRule

/**
 * Immutable UI model representing a domain filtering rule.
 */
data class PolicyRuleUiModel(
    val id: Int,
    val policyId: Int,
    val type: String,
    val target: String,
    val action: String,
    val enabled: Boolean
) {
    val isBlock: Boolean get() = action.equals("block", ignoreCase = true)
    val isAllow: Boolean get() = action.equals("allow", ignoreCase = true)
}

/**
 * Immutable UI model representing a protection policy bundle.
 */
data class PolicyUiModel(
    val id: Int,
    val name: String,
    val safeSearchEnabled: Boolean,
    val safeBrowsingEnabled: Boolean,
    val parentalControlEnabled: Boolean,
    val enabled: Boolean,
    val rules: List<PolicyRuleUiModel>
)

fun PolicyRule.toUiModel() = PolicyRuleUiModel(
    id = id,
    policyId = policyId,
    type = type,
    target = target,
    action = action,
    enabled = enabled
)

fun Policy.toUiModel() = PolicyUiModel(
    id = id,
    name = name,
    safeSearchEnabled = safeSearchEnabled,
    safeBrowsingEnabled = safeBrowsingEnabled,
    parentalControlEnabled = parentalControlEnabled,
    enabled = enabled,
    rules = rules.map { it.toUiModel() }
)
