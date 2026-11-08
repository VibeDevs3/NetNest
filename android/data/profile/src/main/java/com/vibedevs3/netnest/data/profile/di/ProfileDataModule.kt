package com.vibedevs3.netnest.data.profile.di

import com.vibedevs3.netnest.data.profile.remote.ProfileApi
import com.vibedevs3.netnest.data.profile.repository.PreferencesCompanionPairingRepository
import com.vibedevs3.netnest.data.profile.repository.ProfileRepositoryImpl
import com.vibedevs3.netnest.domain.profile.repository.CompanionPairingRepository
import com.vibedevs3.netnest.domain.profile.repository.ProfileRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object ProfileDataModule {
    @Provides
    @Singleton
    fun provideProfileApi(retrofit: Retrofit): ProfileApi {
        return retrofit.create(ProfileApi::class.java)
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class ProfileRepositoryModule {
    @Binds
    @Singleton
    abstract fun bindProfileRepository(
        impl: ProfileRepositoryImpl
    ): ProfileRepository

    @Binds
    @Singleton
    abstract fun bindCompanionPairingRepository(
        impl: PreferencesCompanionPairingRepository
    ): CompanionPairingRepository
}
