package com.vibedevs3.netnest.data.health.di

import com.vibedevs3.netnest.data.health.remote.SystemApi
import com.vibedevs3.netnest.data.health.repository.DnsDiagnosticRepositoryImpl
import com.vibedevs3.netnest.data.health.repository.HealthRepositoryImpl
import com.vibedevs3.netnest.data.health.repository.LiteBoxLocatorImpl
import com.vibedevs3.netnest.data.health.repository.LiteSetupNetworkControllerImpl
import com.vibedevs3.netnest.data.health.repository.NsdBoxDiscoveryRepositoryImpl
import com.vibedevs3.netnest.domain.health.repository.BoxDiscoveryRepository
import com.vibedevs3.netnest.domain.health.repository.DnsDiagnosticRepository
import com.vibedevs3.netnest.domain.health.repository.HealthRepository
import com.vibedevs3.netnest.domain.health.repository.LiteBoxLocator
import com.vibedevs3.netnest.domain.health.repository.LiteSetupNetworkController
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class HealthDataModule {

    @Binds
    @Singleton
    abstract fun bindHealthRepository(
        impl: HealthRepositoryImpl
    ): HealthRepository

    @Binds
    @Singleton
    abstract fun bindBoxDiscoveryRepository(
        impl: NsdBoxDiscoveryRepositoryImpl
    ): BoxDiscoveryRepository

    @Binds
    @Singleton
    abstract fun bindDnsDiagnosticRepository(
        impl: DnsDiagnosticRepositoryImpl
    ): DnsDiagnosticRepository

    @Binds
    @Singleton
    abstract fun bindLiteSetupNetworkController(
        impl: LiteSetupNetworkControllerImpl
    ): LiteSetupNetworkController

    @Binds
    @Singleton
    abstract fun bindLiteBoxLocator(
        impl: LiteBoxLocatorImpl
    ): LiteBoxLocator

    companion object {
        @Provides
        @Singleton
        fun provideSystemApi(retrofit: Retrofit): SystemApi = retrofit.create(SystemApi::class.java)
    }
}
