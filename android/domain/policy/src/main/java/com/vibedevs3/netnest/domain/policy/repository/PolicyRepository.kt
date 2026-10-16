package com.vibedevs3.netnest.domain.policy.repository

import com.vibedevs3.netnest.domain.policy.model.Policy
import com.vibedevs3.netnest.domain.policy.model.PolicyRule
import kotlinx.coroutines.flow.Flow

interface PolicyRepository {
    fun observePolicies(): Flow<List<Policy>>
    fun observePolicy(id: Int): Flow<Policy?>
    suspend fun syncPolicies(): Result<Unit>
    suspend fun createPolicy(
        name: String,
        safeSearch: Boolean,
        safeBrowsing: Boolean,
        parentalControl: Boolean,
        rules: List<PolicyRule> = emptyList()
    ): Result<Policy>
    suspend fun updatePolicy(
        id: Int,
        name: String? = null,
        safeSearch: Boolean? = null,
        safeBrowsing: Boolean? = null,
        parentalControl: Boolean? = null,
        enabled: Boolean? = null
    ): Result<Policy>
    suspend fun deletePolicy(id: Int): Result<Unit>
    suspend fun addRule(
        policyId: Int,
        type: String,
        target: String,
        action: String
    ): Result<PolicyRule>
    suspend fun deleteRule(ruleId: Int): Result<Unit>
}
