package com.vibedevs3.netnest.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.vibedevs3.netnest.core.database.entity.DeviceEntity

@Database(entities = [DeviceEntity::class], version = 1, exportSchema = false)
abstract class NetNestDatabase : RoomDatabase() {
    abstract fun deviceDao(): DeviceDao
}
