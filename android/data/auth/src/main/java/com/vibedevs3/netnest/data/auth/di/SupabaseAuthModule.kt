package com.vibedevs3.netnest.data.auth.di

import com.vibedevs3.netnest.data.auth.BuildConfig
import com.vibedevs3.netnest.data.auth.remote.SupabaseApiKeyInterceptor
import com.vibedevs3.netnest.data.auth.remote.SupabaseProfileApi
import com.vibedevs3.netnest.data.auth.repository.UserProfileRepositoryImpl
import com.vibedevs3.netnest.domain.auth.repository.UserProfileRepository
import com.vibedevs3.netnest.data.auth.remote.SupabaseStorageApi
import com.vibedevs3.netnest.data.auth.repository.AvatarStorageRepositoryImpl
import com.vibedevs3.netnest.domain.auth.repository.AvatarStorageRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import javax.inject.Qualifier
import javax.inject.Singleton

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class SupabaseClient

@Module
@InstallIn(SingletonComponent::class)
abstract class SupabaseAuthModule {

    @Binds
    @Singleton
    abstract fun bindUserProfileRepository(
        impl: UserProfileRepositoryImpl
    ): UserProfileRepository

    @Binds
    @Singleton
    abstract fun bindAvatarStorageRepository(
        impl: AvatarStorageRepositoryImpl
    ): AvatarStorageRepository

    companion object {
        @Provides
        @Singleton
        @SupabaseClient
        fun provideSupabaseOkHttpClient(
            apiKeyInterceptor: SupabaseApiKeyInterceptor
        ): OkHttpClient {
            val logging = HttpLoggingInterceptor().apply {
                level = if (BuildConfig.DEBUG) {
                    HttpLoggingInterceptor.Level.BODY
                } else {
                    HttpLoggingInterceptor.Level.NONE
                }
                redactHeader("Authorization")
                redactHeader("apikey")
            }
            return OkHttpClient.Builder()
                .addInterceptor(apiKeyInterceptor)
                .addInterceptor(logging)
                .build()
        }

        @Provides
        @Singleton
        fun provideSupabaseProfileApi(
            @SupabaseClient okHttpClient: OkHttpClient,
            json: Json
        ): SupabaseProfileApi {
            val contentType = "application/json".toMediaType()
            val baseUrl = if (BuildConfig.SUPABASE_URL.endsWith("/")) {
                BuildConfig.SUPABASE_URL
            } else {
                "${BuildConfig.SUPABASE_URL}/"
            }
            return Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(okHttpClient)
                .addConverterFactory(json.asConverterFactory(contentType))
                .build()
                .create(SupabaseProfileApi::class.java)
        }

        @Provides
        @Singleton
        fun provideSupabaseStorageApi(
            @SupabaseClient okHttpClient: OkHttpClient
        ): SupabaseStorageApi {
            val baseUrl = if (BuildConfig.SUPABASE_URL.endsWith("/")) {
                BuildConfig.SUPABASE_URL
            } else {
                "${BuildConfig.SUPABASE_URL}/"
            }
            return Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(okHttpClient)
                .build()
                .create(SupabaseStorageApi::class.java)
        }
    }
}
