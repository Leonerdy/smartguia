package com.anselmo.smartguia.data.demo

import com.anselmo.smartguia.data.datasource.AuthDataSource
import com.anselmo.smartguia.domain.model.AuthUser
import com.anselmo.smartguia.domain.model.SessionToken
import com.anselmo.smartguia.domain.model.UserId
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Demo implementation of [AuthDataSource].
 *
 * Bypasses Google Sign-In completely — returns a hardcoded user immediately.
 * Used in the `demo` build flavor so the app can be tested without a Google
 * account configured on the device.
 *
 * Lives in `data/src/main/.../demo/` (not testFixtures) because it runs
 * inside the actual app process, not in tests.
 */
@Singleton
class DemoAuthDataSource @Inject constructor() : AuthDataSource {

    @Volatile private var signedIn = false

    private val demoUser = AuthUser(
        id = UserId("demo-user-id"),
        email = "demo@smartguia.app",
        displayName = "Demo User",
    )

    override suspend fun signInWithGoogle(rawNonce: String): Result<AuthUser> {
        signedIn = true
        return Result.success(demoUser)
    }

    override suspend fun signOut() {
        signedIn = false
    }

    override suspend fun isSignedIn(): Boolean = signedIn

    override suspend fun getCurrentUser(): AuthUser? = if (signedIn) demoUser else null

    override suspend fun getSessionToken(): SessionToken? =
        if (signedIn) SessionToken("demo-session-token") else null

    override suspend fun signInWithEmail(email: String, password: String): Result<AuthUser> {
        signedIn = true
        return Result.success(demoUser.copy(email = email))
    }

    override suspend fun register(name: String, email: String, password: String): Result<AuthUser> {
        signedIn = true
        return Result.success(demoUser.copy(email = email, displayName = name))
    }

    override suspend fun forgotPassword(email: String): Result<Unit> =
        Result.success(Unit)

    override suspend fun refreshSessionToken(): SessionToken? = getSessionToken()
}
