package com.vibedevs3.netnest.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.vibedevs3.netnest.core.database.entity.DeviceEntity
import kotlinx.coroutines.flow.Flow

import androidx.room.Update

@Dao
interface DeviceDao {
    @Query("SELECT * FROM devices ORDER BY name ASC")
    fun observeAll(): Flow<List<DeviceEntity>>

    @Query("SELECT * FROM devices WHERE id = :id")
    fun observeById(id: Int): Flow<DeviceEntity?>

    @Query("SELECT * FROM devices WHERE id = :id")
    fun getById(id: Int): DeviceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertAll(devices: List<DeviceEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insert(device: DeviceEntity)

    @Update
    fun update(device: DeviceEntity)

    @Query("DELETE FROM devices WHERE id = :id")
    fun deleteById(id: Int)

    @Query("DELETE FROM devices WHERE id NOT IN (:ids)")
    fun deleteNotIn(ids: List<Int>)

    @Query("UPDATE devices SET profileId = NULL WHERE profileId = :profileId")
    fun unassignProfile(profileId: Int)

    @Query("DELETE FROM devices")
    fun clearAll()
}
