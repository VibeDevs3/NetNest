package com.vibedevs3.netnest.data.policy.repository

import com.vibedevs3.netnest.core.database.PolicyDao
import com.vibedevs3.netnest.core.database.PolicyRuleDao
import com.vibedevs3.netnest.core.database.entity.PolicyEntity
import com.vibedevs3.netnest.core.database.entity.PolicyRuleEntity
import com.vibedevs3.netnest.data.policy.model.PolicyCreateDto
import com.vibedevs3.netnest.data.policy.model.PolicyDto
import com.vibedevs3.netnest.data.policy.model.PolicyRuleDto
import com.vibedevs3.netnest.data.policy.model.PolicyUpdateDto
import com.vibedevs3.netnest.data.policy.model.RuleCreateDto
import com.vibedevs3.netnest.data.policy.remote.PolicyApi
import com.vibedevs3.netnest.domain.policy.model.Policy
import com.vibedevs3.netnest.domain.policy.model.PolicyRule
import com.vibedevs3.netnest.domain.policy.repository.PolicyRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PolicyRepositoryImpl @Inject constructor(
    private val policyApi: PolicyApi,
    private val policyDao: PolicyDao,
    private val policyRuleDao: PolicyRuleDao
) : PolicyRepository {

    override fun observePolicies(): Flow<List<Policy>> {
        return policyDao.observePolicies().flatMapLatest { policyEntities ->
            if (policyEntities.isEmpty()) {
                flowOf(emptyList())
            } else {
                val ruleFlows = policyEntities.map { policy ->
                    policyRuleDao.observeRulesForPolicy(policy.id).map { rules ->
                        policy.toDomain(rules.map { it.toDomain() })
                    }
                }
                combine(ruleFlows) { it.toList() }
            }
        }
    }

    override fun observePolicy(id: Int): Flow<Policy?> {
        return combine(
            policyDao.observePolicy(id),
            policyRuleDao.observeRulesForPolicy(id)
        ) { policyEntity, ruleEntities ->
            policyEntity?.toDomain(ruleEntities.map { it.toDomain() })
        }
    }

    override suspend fun syncPolicies(): Result<Unit> = withContext(Dispatchers.IO) {
        return@withContext try {
            val dtos = policyApi.getPolicies()
            val policyEntities = dtos.map { it.toEntity() }
            val ruleEntities = dtos.flatMap { policy ->
                policy.rules.map { it.toEntity() }
            }
            policyDao.upsertPolicies(policyEntities)
            policyRuleDao.upsertRules(ruleEntities)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun createPolicy(
        name: String,
        safeSearch: Boolean,
        safeBrowsing: Boolean,
        parentalControl: Boolean,
        rules: List<PolicyRule>
    ): Result<Policy> = withContext(Dispatchers.IO) {
        return@withContext try {
            val request = PolicyCreateDto(
                name = name,
                safeSearchEnabled = safeSearch,
                safeBrowsingEnabled = safeBrowsing,
                parentalControlEnabled = parentalControl,
                rules = rules.map {
                    RuleCreateDto(
                        type = it.type,
                        target = it.target,
                        action = it.action,
                        enabled = it.enabled
                    )
                }
            )
            val dto = policyApi.createPolicy(request)
            policyDao.upsertPolicy(dto.toEntity())
            policyRuleDao.upsertRules(dto.rules.map { it.toEntity() })
            Result.success(dto.toDomain())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updatePolicy(
        id: Int,
        name: String?,
        safeSearch: Boolean?,
        safeBrowsing: Boolean?,
        parentalControl: Boolean?,
        enabled: Boolean?
    ): Result<Policy> = withContext(Dispatchers.IO) {
        return@withContext try {
            val request = PolicyUpdateDto(
                name = name,
                safeSearchEnabled = safeSearch,
                safeBrowsingEnabled = safeBrowsing,
                parentalControlEnabled = parentalControl,
                enabled = enabled
            )
            val dto = policyApi.updatePolicy(id, request)
            policyDao.upsertPolicy(dto.toEntity())
            policyRuleDao.upsertRules(dto.rules.map { it.toEntity() })
            Result.success(dto.toDomain())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deletePolicy(id: Int): Result<Unit> = withContext(Dispatchers.IO) {
        return@withContext try {
            val response = policyApi.deletePolicy(id)
            if (response.isSuccessful) {
                policyDao.deletePolicy(id)
                policyRuleDao.deleteRulesForPolicy(id)
                Result.success(Unit)
            } else {
                Result.failure(Exception("Failed to delete policy: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun addRule(
        policyId: Int,
        type: String,
        target: String,
        action: String
    ): Result<PolicyRule> = withContext(Dispatchers.IO) {
        return@withContext try {
            val request = RuleCreateDto(
                type = type,
                target = target,
                action = action,
                enabled = true
            )
            val dto = policyApi.addRule(policyId, request)
            policyRuleDao.upsertRule(dto.toEntity())
            Result.success(dto.toDomain())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteRule(ruleId: Int): Result<Unit> = withContext(Dispatchers.IO) {
        return@withContext try {
            val response = policyApi.deleteRule(ruleId)
            if (response.isSuccessful) {
                policyRuleDao.deleteRule(ruleId)
                Result.success(Unit)
            } else {
                Result.failure(Exception("Failed to delete rule: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

private fun PolicyEntity.toDomain(rules: List<PolicyRule> = emptyList()) = Policy(
    id = id,
    name = name,
    safeSearchEnabled = safeSearchEnabled,
    safeBrowsingEnabled = safeBrowsingEnabled,
    parentalControlEnabled = parentalControlEnabled,
    enabled = enabled,
    rules = rules,
    createdAt = createdAt,
    updatedAt = updatedAt
)

private fun PolicyRuleEntity.toDomain() = PolicyRule(
    id = id,
    policyId = policyId,
    type = type,
    target = target,
    action = action,
    enabled = enabled,
    createdAt = createdAt
)

private fun PolicyDto.toEntity() = PolicyEntity(
    id = id,
    name = name,
    safeSearchEnabled = safeSearchEnabled,
    safeBrowsingEnabled = safeBrowsingEnabled,
    parentalControlEnabled = parentalControlEnabled,
    enabled = enabled,
    createdAt = createdAt ?: "",
    updatedAt = updatedAt ?: ""
)

private fun PolicyRuleDto.toEntity() = PolicyRuleEntity(
    id = id,
    policyId = policyId,
    type = type,
    target = target,
    action = action,
    enabled = enabled,
    createdAt = createdAt ?: ""
)

private fun PolicyDto.toDomain() = Policy(
    id = id,
    name = name,
    safeSearchEnabled = safeSearchEnabled,
    safeBrowsingEnabled = safeBrowsingEnabled,
    parentalControlEnabled = parentalControlEnabled,
    enabled = enabled,
    rules = rules.map { it.toDomain() },
    createdAt = createdAt,
    updatedAt = updatedAt
)

private fun PolicyRuleDto.toDomain() = PolicyRule(
    id = id,
    policyId = policyId,
    type = type,
    target = target,
    action = action,
    enabled = enabled,
    createdAt = createdAt
)
