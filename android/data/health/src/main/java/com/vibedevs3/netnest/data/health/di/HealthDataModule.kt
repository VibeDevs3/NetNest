package com.vibedevs3.netnest.data.health.di

import com.vibedevs3.netnest.data.health.repository.HealthRepositoryImpl
import com.vibedevs3.netnest.domain.health.repository.HealthRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class HealthDataModule {

    @Binds
    @Singleton
    abstract fun bindHealthRepository(
        impl: HealthRepositoryImpl
    ): HealthRepository
}
