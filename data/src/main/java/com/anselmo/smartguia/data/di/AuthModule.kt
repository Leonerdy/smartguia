package com.anselmo.smartguia.data.di

import com.anselmo.smartguia.data.adapter.CredentialManagerAdapter
import com.anselmo.smartguia.data.datasource.AuthDataSource
import com.anselmo.smartguia.data.demo.DemoAuthDataSource
import com.anselmo.smartguia.data.network.AuthApiService
import com.anselmo.smartguia.data.repository.AuthRepositoryImpl
import com.anselmo.smartguia.domain.repository.AuthRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit
import javax.inject.Named
import javax.inject.Provider
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AuthModule {

    @Binds
    @Singleton
    abstract fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository

    companion object {

        /**
         * Provides the correct AuthDataSource based on the build flavor.
         *
         * Provider<T> avoids instantiating CredentialManagerAdapter in demo mode —
         * it accesses ActivityContextHolder which is unnecessary when bypassing
         * real Google Sign-In.
         */
        @Provides
        @Singleton
        fun provideAuthDataSource(
            @Named("isDemoMode") isDemoMode: Boolean,
            real: Provider<CredentialManagerAdapter>,
            demo: Provider<DemoAuthDataSource>,
        ): AuthDataSource = if (isDemoMode) demo.get() else real.get()

        @Provides
        @Singleton
        fun provideAuthApiService(retrofit: Retrofit): AuthApiService =
            retrofit.create(AuthApiService::class.java)
    }
}
