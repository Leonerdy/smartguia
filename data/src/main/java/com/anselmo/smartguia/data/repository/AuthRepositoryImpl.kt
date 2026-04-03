package com.anselmo.smartguia.data.repository

import com.anselmo.smartguia.core.utils.DispatcherProvider
import com.anselmo.smartguia.data.datasource.AuthDataSource
import com.anselmo.smartguia.domain.model.AuthUser
import com.anselmo.smartguia.domain.model.SessionToken
import com.anselmo.smartguia.domain.repository.AuthRepository
import kotlinx.coroutines.withContext
import javax.inject.Inject

class AuthRepositoryImpl @Inject constructor(
    private val dataSource: AuthDataSource,
    private val dispatcher: DispatcherProvider,
) : AuthRepository {

    override suspend fun signInWithGoogle(rawNonce: String): Result<AuthUser> =
        withContext(dispatcher.io) { dataSource.signInWithGoogle(rawNonce) }

    override suspend fun signInWithEmail(email: String, password: String): Result<AuthUser> =
        withContext(dispatcher.io) { dataSource.signInWithEmail(email, password) }

    override suspend fun register(name: String, email: String, password: String): Result<AuthUser> =
        withContext(dispatcher.io) { dataSource.register(name, email, password) }

    override suspend fun forgotPassword(email: String): Result<Unit> =
        withContext(dispatcher.io) { dataSource.forgotPassword(email) }

    override suspend fun signOut() =
        withContext(dispatcher.io) { dataSource.signOut() }

    override suspend fun isSignedIn(): Boolean =
        withContext(dispatcher.io) { dataSource.isSignedIn() }

    override suspend fun getCurrentUser(): AuthUser? =
        withContext(dispatcher.io) { dataSource.getCurrentUser() }

    override suspend fun getSessionToken(): SessionToken? =
        withContext(dispatcher.io) { dataSource.getSessionToken() }

    override suspend fun refreshSessionToken(): SessionToken? =
        withContext(dispatcher.io) { dataSource.refreshSessionToken() }
}
