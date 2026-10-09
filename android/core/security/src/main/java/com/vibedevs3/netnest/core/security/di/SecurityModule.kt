package com.vibedevs3.netnest.core.security.di

import android.content.Context
import com.vibedevs3.netnest.core.security.crypto.AndroidKeyStoreCipherManager
import com.vibedevs3.netnest.core.security.crypto.CipherManager
import com.vibedevs3.netnest.core.security.storage.EncryptedTokenDataStore
import com.vibedevs3.netnest.core.security.storage.TokenDataStore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object SecurityModule {

    @Provides
    @Singleton
    fun provideCipherManager(): CipherManager {
        return AndroidKeyStoreCipherManager()
    }

    @Provides
    @Singleton
    fun provideTokenDataStore(
        @ApplicationContext context: Context,
        cipherManager: CipherManager
    ): TokenDataStore {
        return EncryptedTokenDataStore(context, cipherManager)
    }
}
