package com.vibedevs3.netnest.domain.policy.usecase

import com.vibedevs3.netnest.domain.policy.model.PolicyRule
import com.vibedevs3.netnest.domain.policy.repository.PolicyRepository
import javax.inject.Inject

class AddPolicyRuleUseCase @Inject constructor(
    private val policyRepository: PolicyRepository
) {
    suspend operator fun invoke(
        policyId: Int,
        type: String,
        target: String,
        action: String
    ): Result<PolicyRule> {
        if (target.isBlank()) {
            return Result.failure(IllegalArgumentException("Rule target cannot be blank"))
        }
        return policyRepository.addRule(
            policyId = policyId,
            type = type.trim().uppercase(),
            target = target.trim().lowercase(),
            action = action.trim().uppercase()
        )
    }
}
