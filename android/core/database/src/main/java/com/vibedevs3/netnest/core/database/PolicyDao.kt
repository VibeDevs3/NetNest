package com.vibedevs3.netnest.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.vibedevs3.netnest.core.database.entity.PolicyEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PolicyDao {
    @Query("SELECT * FROM policies ORDER BY id ASC")
    fun observePolicies(): Flow<List<PolicyEntity>>

    @Query("SELECT * FROM policies WHERE id = :id")
    fun observePolicy(id: Int): Flow<PolicyEntity?>

    @Query("SELECT * FROM policies WHERE id = :id")
    fun getPolicyById(id: Int): PolicyEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun upsertPolicies(policies: List<PolicyEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun upsertPolicy(policy: PolicyEntity)

    @Query("DELETE FROM policies WHERE id = :id")
    fun deletePolicy(id: Int)

    @Query("DELETE FROM policies")
    fun clearPolicies()
}
