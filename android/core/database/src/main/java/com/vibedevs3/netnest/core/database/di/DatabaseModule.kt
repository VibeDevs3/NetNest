package com.vibedevs3.netnest.core.database.di

import android.content.Context
import androidx.room.Room
import com.vibedevs3.netnest.core.database.ALL_MIGRATIONS
import com.vibedevs3.netnest.core.database.BuildConfig
import com.vibedevs3.netnest.core.database.DeviceDao
import com.vibedevs3.netnest.core.database.NetNestDatabase
import com.vibedevs3.netnest.core.database.PolicyDao
import com.vibedevs3.netnest.core.database.PolicyRuleDao
import com.vibedevs3.netnest.core.database.ProfileDao
import com.vibedevs3.netnest.core.database.ScheduleDao
import com.vibedevs3.netnest.core.database.TrafficDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): NetNestDatabase {
        val builder = Room.databaseBuilder(
            context,
            NetNestDatabase::class.java,
            "netnest.db"
        ).addMigrations(*ALL_MIGRATIONS)

        // Destructive fallback is a debug-only convenience for schema churn.
        // Release builds must never silently wipe a family's configuration.
        if (BuildConfig.DEBUG) {
            builder.fallbackToDestructiveMigration()
        }

        return builder.build()
    }

    @Provides
    fun provideDeviceDao(database: NetNestDatabase): DeviceDao {
        return database.deviceDao()
    }

    @Provides
    fun provideProfileDao(database: NetNestDatabase): ProfileDao {
        return database.profileDao()
    }

    @Provides
    fun providePolicyDao(database: NetNestDatabase): PolicyDao {
        return database.policyDao()
    }

    @Provides
    fun providePolicyRuleDao(database: NetNestDatabase): PolicyRuleDao {
        return database.policyRuleDao()
    }

    @Provides
    fun provideScheduleDao(database: NetNestDatabase): ScheduleDao {
        return database.scheduleDao()
    }

    @Provides
    fun provideTrafficDao(database: NetNestDatabase): TrafficDao {
        return database.trafficDao()
    }
}
