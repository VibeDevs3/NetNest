package com.vibedevs3.netnest.domain.policy.usecase

import com.vibedevs3.netnest.domain.policy.model.Policy
import com.vibedevs3.netnest.domain.policy.repository.PolicyRepository
import javax.inject.Inject

class UpdatePolicyUseCase @Inject constructor(
    private val policyRepository: PolicyRepository
) {
    suspend operator fun invoke(
        id: Int,
        name: String? = null,
        safeSearch: Boolean? = null,
        safeBrowsing: Boolean? = null,
        parentalControl: Boolean? = null,
        enabled: Boolean? = null
    ): Result<Policy> {
        if (name != null && name.isBlank()) {
            return Result.failure(IllegalArgumentException("Policy name cannot be blank"))
        }
        return policyRepository.updatePolicy(
            id = id,
            name = name?.trim(),
            safeSearch = safeSearch,
            safeBrowsing = safeBrowsing,
            parentalControl = parentalControl,
            enabled = enabled
        )
    }
}
