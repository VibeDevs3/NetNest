package com.vibedevs3.netnest.domain.policy.usecase

import com.vibedevs3.netnest.domain.policy.repository.PolicyRepository
import javax.inject.Inject

class SyncPoliciesUseCase @Inject constructor(
    private val policyRepository: PolicyRepository
) {
    suspend operator fun invoke(): Result<Unit> = policyRepository.syncPolicies()
}
