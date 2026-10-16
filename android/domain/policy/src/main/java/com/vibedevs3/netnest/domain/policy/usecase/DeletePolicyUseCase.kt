package com.vibedevs3.netnest.domain.policy.usecase

import com.vibedevs3.netnest.domain.policy.repository.PolicyRepository
import javax.inject.Inject

class DeletePolicyUseCase @Inject constructor(
    private val policyRepository: PolicyRepository
) {
    suspend operator fun invoke(id: Int): Result<Unit> = policyRepository.deletePolicy(id)
}
