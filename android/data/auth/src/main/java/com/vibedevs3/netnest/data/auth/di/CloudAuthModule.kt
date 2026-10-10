package com.vibedevs3.netnest.data.auth.di

import com.vibedevs3.netnest.data.auth.repository.MockCloudAuthRepository
import com.vibedevs3.netnest.domain.auth.repository.CloudAuthRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class CloudAuthModule {

    @Binds
    @Singleton
    abstract fun bindCloudAuthRepository(
        mockCloudAuthRepository: MockCloudAuthRepository
    ): CloudAuthRepository
}
