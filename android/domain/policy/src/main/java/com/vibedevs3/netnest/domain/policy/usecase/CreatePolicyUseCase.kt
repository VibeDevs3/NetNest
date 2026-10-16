package com.vibedevs3.netnest.domain.policy.usecase

import com.vibedevs3.netnest.domain.policy.model.Policy
import com.vibedevs3.netnest.domain.policy.model.PolicyRule
import com.vibedevs3.netnest.domain.policy.repository.PolicyRepository
import javax.inject.Inject

class CreatePolicyUseCase @Inject constructor(
    private val policyRepository: PolicyRepository
) {
    suspend operator fun invoke(
        name: String,
        safeSearch: Boolean = false,
        safeBrowsing: Boolean = false,
        parentalControl: Boolean = false,
        rules: List<PolicyRule> = emptyList()
    ): Result<Policy> {
        if (name.isBlank()) {
            return Result.failure(IllegalArgumentException("Policy name cannot be blank"))
        }
        return policyRepository.createPolicy(
            name = name.trim(),
            safeSearch = safeSearch,
            safeBrowsing = safeBrowsing,
            parentalControl = parentalControl,
            rules = rules
        )
    }
}
