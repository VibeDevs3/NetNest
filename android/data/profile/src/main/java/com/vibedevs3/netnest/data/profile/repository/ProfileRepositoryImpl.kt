package com.vibedevs3.netnest.data.profile.repository

import com.vibedevs3.netnest.core.database.DeviceDao
import com.vibedevs3.netnest.core.database.ProfileDao
import com.vibedevs3.netnest.core.database.entity.ProfileEntity
import com.vibedevs3.netnest.data.profile.remote.ProfileApi
import com.vibedevs3.netnest.data.profile.remote.ProfileCreateRequest
import com.vibedevs3.netnest.data.profile.remote.ProfileDto
import com.vibedevs3.netnest.data.profile.remote.ProfileUpdateRequest
import com.vibedevs3.netnest.domain.profile.model.Profile
import com.vibedevs3.netnest.domain.profile.repository.ProfileRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProfileRepositoryImpl @Inject constructor(
    private val profileApi: ProfileApi,
    private val profileDao: ProfileDao,
    private val deviceDao: DeviceDao
) : ProfileRepository {

    override fun observeProfiles(): Flow<List<Profile>> {
        return profileDao.observeAll().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun observeProfile(id: Int): Flow<Profile?> {
        return profileDao.observeById(id).map { entity ->
            entity?.toDomain()
        }
    }

    override suspend fun syncProfiles(): Result<Unit> = withContext(Dispatchers.IO) {
        return@withContext try {
            val dtos = profileApi.getProfiles()
            profileDao.insertAll(dtos.map { it.toEntity() })
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun createProfile(
        name: String,
        description: String?,
        enabled: Boolean,
        policyId: Int?
    ): Result<Profile> = withContext(Dispatchers.IO) {
        return@withContext try {
            val dto = profileApi.createProfile(
                ProfileCreateRequest(
                    name = name,
                    description = description,
                    enabled = enabled,
                    policyId = policyId
                )
            )
            profileDao.insert(dto.toEntity())
            Result.success(dto.toDomain())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateProfile(
        id: Int,
        name: String?,
        description: String?,
        enabled: Boolean?,
        policyId: Int?
    ): Result<Profile> = withContext(Dispatchers.IO) {
        return@withContext try {
            val dto = profileApi.updateProfile(
                profileId = id,
                request = ProfileUpdateRequest(
                    name = name,
                    description = description,
                    enabled = enabled,
                    policyId = policyId
                )
            )
            profileDao.insert(dto.toEntity())
            Result.success(dto.toDomain())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteProfile(id: Int): Result<Unit> = withContext(Dispatchers.IO) {
        return@withContext try {
            val response = profileApi.deleteProfile(id)
            if (response.isSuccessful) {
                profileDao.deleteById(id)
                deviceDao.unassignProfile(id)
                Result.success(Unit)
            } else {
                Result.failure(Exception("Failed to delete profile: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

// Mappers

fun ProfileEntity.toDomain(): Profile {
    return Profile(
        id = id,
        name = name,
        description = description,
        enabled = enabled,
        policyId = policyId,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

fun ProfileDto.toEntity(): ProfileEntity {
    return ProfileEntity(
        id = id,
        name = name,
        description = description,
        enabled = enabled,
        policyId = policyId,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

fun ProfileDto.toDomain(): Profile = toEntity().toDomain()
