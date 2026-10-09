package com.vibedevs3.netnest.data.device.di

import com.vibedevs3.netnest.data.device.remote.DeviceApi
import com.vibedevs3.netnest.data.device.repository.DeviceRepositoryImpl
import com.vibedevs3.netnest.domain.device.repository.DeviceRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DeviceDataModule {
    @Provides
    @Singleton
    fun provideDeviceApi(retrofit: Retrofit): DeviceApi {
        return retrofit.create(DeviceApi::class.java)
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class DeviceRepositoryModule {
    @Binds
    @Singleton
    abstract fun bindDeviceRepository(
        impl: DeviceRepositoryImpl
    ): DeviceRepository
}
