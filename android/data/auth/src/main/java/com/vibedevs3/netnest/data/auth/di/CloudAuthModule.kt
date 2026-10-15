package com.vibedevs3.netnest.data.auth.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import com.google.firebase.auth.FirebaseAuth
import com.vibedevs3.netnest.core.network.BoxHostProvider
import com.vibedevs3.netnest.data.auth.repository.DataStoreAppSettingsRepository
import com.vibedevs3.netnest.data.auth.repository.FirebaseAuthRepositoryImpl
import com.vibedevs3.netnest.domain.auth.repository.AppSettingsRepository
import com.vibedevs3.netnest.domain.auth.repository.CloudAuthRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "app_settings")

@Module
@InstallIn(SingletonComponent::class)
abstract class CloudAuthModule {

    @Binds
    @Singleton
    abstract fun bindCloudAuthRepository(
        firebaseAuthRepositoryImpl: FirebaseAuthRepositoryImpl
    ): CloudAuthRepository

    @Binds
    @Singleton
    abstract fun bindAppSettingsRepository(
        dataStoreAppSettingsRepository: DataStoreAppSettingsRepository
    ): AppSettingsRepository

    @Binds
    @Singleton
    abstract fun bindBoxHostProvider(
        dataStoreAppSettingsRepository: DataStoreAppSettingsRepository
    ): BoxHostProvider

    
    companion object {
        @Provides
        @Singleton
        fun provideFirebaseAuth(): FirebaseAuth = FirebaseAuth.getInstance()

        @Provides
        @Singleton
        fun provideAppSettingsDataStore(
            @ApplicationContext context: Context
        ): DataStore<Preferences> = context.dataStore
    }
}
