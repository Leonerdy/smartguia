package com.anselmo.smartguia.domain.fake

import com.anselmo.smartguia.domain.model.AuthUser
import com.anselmo.smartguia.domain.model.SessionToken
import com.anselmo.smartguia.domain.repository.AuthRepository

/**
 * Shared test double for [AuthRepository].
 * Lives in testFixtures so both :domain and :feature-auth tests can use the same fake
 * without duplication. Any change to [AuthRepository] only needs one update here.
 */
class FakeAuthRepository : AuthRepository {

    private var signInResult: Result<AuthUser>? = null
    private var signInWithEmailResult: Result<AuthUser>? = null
    private var registerResult: Result<AuthUser>? = null
    private var forgotPasswordResult: Result<Unit>? = null
    private var currentUser: AuthUser? = null

    fun setSignInSuccess(user: AuthUser) {
        signInResult = Result.success(user)
        currentUser = user
    }

    fun setSignInFailure(error: Throwable) {
        signInResult = Result.failure(error)
        currentUser = null
    }

    fun setSignInWithEmailResult(result: Result<AuthUser>) {
        signInWithEmailResult = result
        result.getOrNull()?.let { currentUser = it }
    }

    fun setRegisterResult(result: Result<AuthUser>) {
        registerResult = result
        result.getOrNull()?.let { currentUser = it }
    }

    fun setForgotPasswordResult(result: Result<Unit>) {
        forgotPasswordResult = result
    }

    fun setCurrentUser(user: AuthUser?) {
        currentUser = user
    }

    override suspend fun signInWithGoogle(rawNonce: String): Result<AuthUser> =
        signInResult ?: Result.failure(IllegalStateException("No result configured in FakeAuthRepository"))

    override suspend fun signInWithEmail(email: String, password: String): Result<AuthUser> {
        val result = signInWithEmailResult
            ?: Result.failure(IllegalStateException("No signInWithEmail result configured"))
        result.getOrNull()?.let { currentUser = it }
        return result
    }

    override suspend fun register(name: String, email: String, password: String): Result<AuthUser> {
        val result = registerResult
            ?: Result.failure(IllegalStateException("No register result configured"))
        result.getOrNull()?.let { currentUser = it }
        return result
    }

    override suspend fun forgotPassword(email: String): Result<Unit> =
        forgotPasswordResult
            ?: Result.failure(IllegalStateException("No forgotPassword result configured"))

    override suspend fun signOut() {
        currentUser = null
    }

    override suspend fun isSignedIn(): Boolean = currentUser != null

    override suspend fun getCurrentUser(): AuthUser? = currentUser

    override suspend fun getSessionToken(): SessionToken? =
        currentUser?.let { SessionToken("fake-session-token") }

    override suspend fun refreshSessionToken(): SessionToken? = getSessionToken()
}
