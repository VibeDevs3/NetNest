package com.vibedevs3.netnest.data.policy.remote

import com.vibedevs3.netnest.data.policy.model.PolicyCreateDto
import com.vibedevs3.netnest.data.policy.model.PolicyDto
import com.vibedevs3.netnest.data.policy.model.PolicyRuleDto
import com.vibedevs3.netnest.data.policy.model.PolicyUpdateDto
import com.vibedevs3.netnest.data.policy.model.RuleCreateDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface PolicyApi {
    @GET("policies")
    suspend fun getPolicies(
        @Query("skip") skip: Int = 0,
        @Query("limit") limit: Int = 100
    ): List<PolicyDto>

    @POST("policies")
    suspend fun createPolicy(
        @Body request: PolicyCreateDto
    ): PolicyDto

    @GET("policies/{policy_id}")
    suspend fun getPolicy(
        @Path("policy_id") policyId: Int
    ): PolicyDto

    @PUT("policies/{policy_id}")
    suspend fun updatePolicy(
        @Path("policy_id") policyId: Int,
        @Body request: PolicyUpdateDto
    ): PolicyDto

    @DELETE("policies/{policy_id}")
    suspend fun deletePolicy(
        @Path("policy_id") policyId: Int
    ): Response<Unit>

    @POST("policies/{policy_id}/rules")
    suspend fun addRule(
        @Path("policy_id") policyId: Int,
        @Body request: RuleCreateDto
    ): PolicyRuleDto

    @DELETE("policies/rules/{rule_id}")
    suspend fun deleteRule(
        @Path("rule_id") ruleId: Int
    ): Response<Unit>
}
