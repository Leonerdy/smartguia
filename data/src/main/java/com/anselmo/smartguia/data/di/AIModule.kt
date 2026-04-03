package com.anselmo.smartguia.data.di

import com.anselmo.smartguia.data.adapter.BackendAIAdapter
import com.anselmo.smartguia.data.datasource.AIDataSource
import com.anselmo.smartguia.data.demo.DemoAIDataSource
import com.anselmo.smartguia.data.network.AIApiService
import com.anselmo.smartguia.data.network.AuthInterceptor
import com.anselmo.smartguia.data.network.SmartGuiaAuthenticator
import com.anselmo.smartguia.data.repository.AIRepositoryImpl
import com.anselmo.smartguia.domain.repository.AIRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import com.anselmo.smartguia.data.BuildConfig
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Named
import javax.inject.Provider
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AIModule {

    @Binds
    @Singleton
    abstract fun bindAIRepository(impl: AIRepositoryImpl): AIRepository

    companion object {

        /**
         * Selects the correct AIDataSource for the current flavor.
         * Provider<T> ensures only the active implementation is instantiated —
         * BackendAIAdapter (and its Retrofit/OkHttp chain) is never created in demo mode.
         */
        @Provides
        @Singleton
        fun provideAIDataSource(
            @Named("isDemoMode") isDemoMode: Boolean,
            demo: Provider<DemoAIDataSource>,
            prod: Provider<BackendAIAdapter>,
        ): AIDataSource = if (isDemoMode) demo.get() else prod.get()

        @Provides
        @Singleton
        fun provideOkHttpClient(
            authInterceptor: AuthInterceptor,
            authenticator: SmartGuiaAuthenticator,
        ): OkHttpClient =
            OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS) // long for SSE streaming
                .writeTimeout(15, TimeUnit.SECONDS)
                .addInterceptor(authInterceptor)
                .authenticator(authenticator)
                .addInterceptor(
                    HttpLoggingInterceptor().apply {
                        level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BODY
                                else HttpLoggingInterceptor.Level.NONE
                    }
                )
                .build()

        @Provides
        @Singleton
        fun provideRetrofit(
            okHttpClient: OkHttpClient,
            @Named("backendUrl") backendUrl: String,
        ): Retrofit = Retrofit.Builder()
            .baseUrl(backendUrl.ifBlank { "http://localhost/" }) // fallback avoids crash in prod without URL
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        @Provides
        @Singleton
        fun provideAIApiService(retrofit: Retrofit): AIApiService =
            retrofit.create(AIApiService::class.java)
    }
}
