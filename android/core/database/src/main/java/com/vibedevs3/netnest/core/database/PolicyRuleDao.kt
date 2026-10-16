package com.vibedevs3.netnest.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.vibedevs3.netnest.core.database.entity.PolicyRuleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PolicyRuleDao {
    @Query("SELECT * FROM policy_rules WHERE policyId = :policyId ORDER BY id ASC")
    fun observeRulesForPolicy(policyId: Int): Flow<List<PolicyRuleEntity>>

    @Query("SELECT * FROM policy_rules WHERE policyId = :policyId ORDER BY id ASC")
    fun getRulesForPolicy(policyId: Int): List<PolicyRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun upsertRules(rules: List<PolicyRuleEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun upsertRule(rule: PolicyRuleEntity)

    @Query("DELETE FROM policy_rules WHERE id = :ruleId")
    fun deleteRule(ruleId: Int)

    @Query("DELETE FROM policy_rules WHERE policyId = :policyId")
    fun deleteRulesForPolicy(policyId: Int)

    @Query("DELETE FROM policy_rules")
    fun clearRules()
}
