package com.vibedevs3.netnest.domain.profile.repository

import com.vibedevs3.netnest.domain.profile.model.Profile
import kotlinx.coroutines.flow.Flow

interface ProfileRepository {
    fun observeProfiles(): Flow<List<Profile>>
    fun observeProfile(id: Int): Flow<Profile?>
    suspend fun syncProfiles(): Result<Unit>
    suspend fun createProfile(
        name: String,
        description: String? = null,
        enabled: Boolean = true,
        policyId: Int? = null
    ): Result<Profile>
    suspend fun updateProfile(
        id: Int,
        name: String? = null,
        description: String? = null,
        enabled: Boolean? = null,
        policyId: Int? = null
    ): Result<Profile>
    suspend fun deleteProfile(id: Int): Result<Unit>
}
