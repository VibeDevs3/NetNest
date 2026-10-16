package com.vibedevs3.netnest.data.policy.di

import com.vibedevs3.netnest.data.policy.remote.PolicyApi
import com.vibedevs3.netnest.data.policy.repository.PolicyRepositoryImpl
import com.vibedevs3.netnest.domain.policy.repository.PolicyRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object PolicyDataModule {
    @Provides
    @Singleton
    fun providePolicyApi(retrofit: Retrofit): PolicyApi {
        return retrofit.create(PolicyApi::class.java)
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class PolicyRepositoryModule {
    @Binds
    @Singleton
    abstract fun bindPolicyRepository(
        impl: PolicyRepositoryImpl
    ): PolicyRepository
}
