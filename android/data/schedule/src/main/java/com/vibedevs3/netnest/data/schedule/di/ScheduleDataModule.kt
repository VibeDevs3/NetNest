package com.vibedevs3.netnest.data.schedule.di

import com.vibedevs3.netnest.data.schedule.remote.ScheduleApi
import com.vibedevs3.netnest.data.schedule.repository.ScheduleRepositoryImpl
import com.vibedevs3.netnest.domain.schedule.repository.ScheduleRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class ScheduleDataModule {

    @Binds
    @Singleton
    abstract fun bindScheduleRepository(
        impl: ScheduleRepositoryImpl
    ): ScheduleRepository

    companion object {
        @Provides
        @Singleton
        fun provideScheduleApi(retrofit: Retrofit): ScheduleApi {
            return retrofit.create(ScheduleApi::class.java)
        }
    }
}
