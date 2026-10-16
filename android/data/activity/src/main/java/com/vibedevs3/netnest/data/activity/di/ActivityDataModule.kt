package com.vibedevs3.netnest.data.activity.di

import com.vibedevs3.netnest.data.activity.remote.ActivityApi
import com.vibedevs3.netnest.data.activity.repository.ActivityRepositoryImpl
import com.vibedevs3.netnest.domain.activity.repository.ActivityRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class ActivityDataModule {

    @Binds
    @Singleton
    abstract fun bindActivityRepository(
        impl: ActivityRepositoryImpl
    ): ActivityRepository

    companion object {
        @Provides
        @Singleton
        fun provideActivityApi(retrofit: Retrofit): ActivityApi {
            return retrofit.create(ActivityApi::class.java)
        }
    }
}
