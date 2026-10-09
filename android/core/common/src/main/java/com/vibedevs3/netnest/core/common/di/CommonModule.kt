package com.vibedevs3.netnest.core.common.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object CommonModule {

    @Provides
    @Singleton
    @Named("appGreeting")
    fun provideAppGreeting(): String {
        return "NetNest Guardian"
    }
}
