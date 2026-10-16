package com.vibedevs3.netnest.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.vibedevs3.netnest.core.database.entity.ProfileEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
    @Query("SELECT * FROM profiles ORDER BY name ASC")
    fun observeAll(): Flow<List<ProfileEntity>>

    @Query("SELECT * FROM profiles WHERE id = :id")
    fun observeById(id: Int): Flow<ProfileEntity?>

    @Query("SELECT * FROM profiles WHERE id = :id")
    fun getById(id: Int): ProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertAll(profiles: List<ProfileEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insert(profile: ProfileEntity)

    @Update
    fun update(profile: ProfileEntity)

    @Query("DELETE FROM profiles WHERE id = :id")
    fun deleteById(id: Int)

    @Query("DELETE FROM profiles")
    fun clearAll()
}
