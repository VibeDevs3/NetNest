package com.vibedevs3.netnest.domain.policy.usecase

import com.vibedevs3.netnest.domain.policy.model.Policy
import com.vibedevs3.netnest.domain.policy.repository.PolicyRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObservePoliciesUseCase @Inject constructor(
    private val policyRepository: PolicyRepository
) {
    operator fun invoke(): Flow<List<Policy>> = policyRepository.observePolicies()
}
