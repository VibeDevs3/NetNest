package com.vibedevs3.netnest.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.vibedevs3.netnest.core.database.entity.ScheduleEntity
import kotlinx.coroutines.flow.Flow

/**
 * Room Data Access Object for schedules.
 */
@Dao
interface ScheduleDao {
    @Query("SELECT * FROM schedules ORDER BY id ASC")
    fun observeSchedules(): Flow<List<ScheduleEntity>>

    @Query("SELECT * FROM schedules WHERE id = :id")
    fun observeSchedule(id: Int): Flow<ScheduleEntity?>

    @Query("SELECT * FROM schedules WHERE id = :id")
    fun getScheduleById(id: Int): ScheduleEntity?

    @Query("SELECT * FROM schedules WHERE policyId = :policyId ORDER BY id ASC")
    fun observeSchedulesForPolicy(policyId: Int): Flow<List<ScheduleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun upsertSchedules(schedules: List<ScheduleEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun upsertSchedule(schedule: ScheduleEntity)

    @Query("DELETE FROM schedules WHERE id = :id")
    fun deleteSchedule(id: Int)

    @Query("DELETE FROM schedules WHERE policyId = :policyId")
    fun deleteSchedulesForPolicy(policyId: Int)

    @Query("DELETE FROM schedules")
    fun clearSchedules()
}
