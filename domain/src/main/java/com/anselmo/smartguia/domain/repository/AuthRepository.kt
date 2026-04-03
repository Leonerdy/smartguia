package com.anselmo.smartguia.domain.repository

import com.anselmo.smartguia.domain.model.AuthUser
import com.anselmo.smartguia.domain.model.SessionToken

interface AuthRepository {
    suspend fun signInWithGoogle(rawNonce: String): Result<AuthUser>
    suspend fun signInWithEmail(email: String, password: String): Result<AuthUser>
    suspend fun register(name: String, email: String, password: String): Result<AuthUser>
    suspend fun forgotPassword(email: String): Result<Unit>
    suspend fun signOut()
    // suspend allows future implementations to read from DataStore/Room
    // without breaking the interface contract
    suspend fun isSignedIn(): Boolean
    suspend fun getCurrentUser(): AuthUser?

    /**
     * Returns the current session token for authenticating backend requests.
     *
     * Currently: returns the Google ID token directly (temporary until backend exists).
     * Future: returns a backend-issued JWT obtained via POST /auth/verify, refreshed
     * automatically when expired via POST /auth/refresh.
     */
    suspend fun getSessionToken(): SessionToken?

    /**
     * Attempts to refresh an expired session token.
     *
     * Currently: re-reads the persisted token (no actual refresh — backend not available).
     * Future: calls POST /auth/refresh or re-exchanges the Google credential silently.
     *
     * @return refreshed token, or null if refresh failed (user must sign in again).
     */
    suspend fun refreshSessionToken(): SessionToken?
}
