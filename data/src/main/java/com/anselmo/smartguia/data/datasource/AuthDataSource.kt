package com.anselmo.smartguia.data.datasource

import com.anselmo.smartguia.domain.model.AuthUser
import com.anselmo.smartguia.domain.model.SessionToken

/**
 * Abstrai a fonte de dados de autenticação.
 * Atualmente implementado por [CredentialManagerAdapter] (in-memory session).
 * Futuro: pode adicionar [LocalAuthDataSource] para cache de sessão em DataStore.
 */
interface AuthDataSource {
    suspend fun signInWithGoogle(rawNonce: String): Result<AuthUser>
    suspend fun signInWithEmail(email: String, password: String): Result<AuthUser>
    suspend fun register(name: String, email: String, password: String): Result<AuthUser>
    suspend fun forgotPassword(email: String): Result<Unit>
    suspend fun signOut()
    suspend fun isSignedIn(): Boolean
    suspend fun getCurrentUser(): AuthUser?
    suspend fun getSessionToken(): SessionToken?
    suspend fun refreshSessionToken(): SessionToken?
}
