package com.vibedevs3.netnest.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.vibedevs3.netnest.core.database.entity.DeviceEntity
import com.vibedevs3.netnest.core.database.entity.PolicyEntity
import com.vibedevs3.netnest.core.database.entity.PolicyRuleEntity
import com.vibedevs3.netnest.core.database.entity.ProfileEntity
import com.vibedevs3.netnest.core.database.entity.ScheduleEntity
import com.vibedevs3.netnest.core.database.entity.TrafficBucketEntity
import com.vibedevs3.netnest.core.database.entity.TrafficSeriesMetaEntity

@Database(
    entities = [
        DeviceEntity::class,
        ProfileEntity::class,
        PolicyEntity::class,
        PolicyRuleEntity::class,
        ScheduleEntity::class,
        TrafficBucketEntity::class,
        TrafficSeriesMetaEntity::class
    ],
    version = 7,
    exportSchema = true
)
abstract class NetNestDatabase : RoomDatabase() {
    abstract fun deviceDao(): DeviceDao
    abstract fun profileDao(): ProfileDao
    abstract fun policyDao(): PolicyDao
    abstract fun policyRuleDao(): PolicyRuleDao
    abstract fun scheduleDao(): ScheduleDao
    abstract fun trafficDao(): TrafficDao
}
