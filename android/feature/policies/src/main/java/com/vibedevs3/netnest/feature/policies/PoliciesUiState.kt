package com.vibedevs3.netnest.feature.policies

import com.vibedevs3.netnest.core.ui.text.UiText

enum class RuleFilter {
    ALL,
    BLOCKED,
    ALLOWED
}

/**
 * Summary of which profiles and devices this policy currently applies to.
 */
data class PolicyScopeUiModel(
    val assignedProfileNames: List<String> = emptyList(),
    val overrideDeviceNames: List<String> = emptyList(),
    val isDefaultPolicy: Boolean = false
)

/**
 * UI State for the Policies screen.
 */
data class PoliciesUiState(
    val isBoxConnected: Boolean = false,
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val policies: List<PolicyUiModel> = emptyList(),
    val selectedPolicy: PolicyUiModel? = null,
    val policyScope: PolicyScopeUiModel = PolicyScopeUiModel(),
    val rulesFilter: RuleFilter = RuleFilter.ALL,
    val isAddingRule: Boolean = false,
    val addRuleTargetInput: String = "",
    val addRuleAction: String = "block",
    val addRuleTargetError: UiText? = null,
    val isSubmittingRule: Boolean = false,
    val ruleToDelete: PolicyRuleUiModel? = null,
    val isDeletingRule: Boolean = false,
    val updatingToggle: String? = null,
    val errorMessage: UiText? = null
) {
    /**
     * Filtered list of custom rules according to selected [rulesFilter].
     * Excludes category rules (which have type = "category").
     */
    val customRules: List<PolicyRuleUiModel>
        get() {
            val allCustom = selectedPolicy?.rules?.filter { !it.type.equals("category", ignoreCase = true) } ?: emptyList()
            return when (rulesFilter) {
                RuleFilter.ALL -> allCustom
                RuleFilter.BLOCKED -> allCustom.filter { it.isBlock }
                RuleFilter.ALLOWED -> allCustom.filter { it.isAllow }
            }
        }

    /**
     * Helper to check whether a specific category is currently blocked.
     */
    fun isCategoryBlocked(categoryKey: String): Boolean {
        val rule = selectedPolicy?.rules?.find {
            it.type.equals("category", ignoreCase = true) && it.target.equals(categoryKey, ignoreCase = true)
        }
        return rule != null && rule.isBlock && rule.enabled
    }
}

/**
 * One-off events for the Policies screen.
 */
sealed interface PoliciesEvent {
    data object NavigateToConnectBox : PoliciesEvent
    data class ShowMessage(val message: UiText) : PoliciesEvent
}
