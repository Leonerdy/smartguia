package com.anselmo.smartguia.data.adapter

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.anselmo.smartguia.core.activity.ActivityContextHolder
import com.anselmo.smartguia.data.datasource.AuthDataSource
import com.anselmo.smartguia.data.dto.ForgotPasswordRequest
import com.anselmo.smartguia.data.dto.LoginRequest
import com.anselmo.smartguia.data.dto.RegisterRequest
import com.anselmo.smartguia.data.network.AuthApiService
import com.anselmo.smartguia.domain.error.AuthError
import com.anselmo.smartguia.domain.model.AuthUser
import com.anselmo.smartguia.domain.model.SessionToken
import com.anselmo.smartguia.domain.model.UserId
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import java.io.IOException
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

/**
 * ACL (Anti-Corruption Layer) — isolates Credential Manager SDK and backend auth
 * API from the domain. Handles both Google Sign-In (via Credential Manager) and
 * email/password auth (via backend API).
 */
@Singleton
class CredentialManagerAdapter @Inject constructor(
    @ApplicationContext context: Context,
    private val activityContextHolder: ActivityContextHolder,
    private val dataStore: DataStore<Preferences>,
    private val authApiService: AuthApiService,
) : AuthDataSource {

    // Created once at construction — CredentialManager.create() is not cheap.
    private val credentialManager = CredentialManager.create(context)

    private companion object {
        val KEY_USER_ID = stringPreferencesKey("auth_user_id")
        val KEY_USER_EMAIL = stringPreferencesKey("auth_user_email")
        val KEY_USER_DISPLAY_NAME = stringPreferencesKey("auth_user_display_name")
        val KEY_SESSION_TOKEN = stringPreferencesKey("auth_session_token")
    }

    override suspend fun signInWithGoogle(rawNonce: String): Result<AuthUser> = runCatching {
        // CredentialManager requires an Activity context to attach the account selector UI.
        // Throwing here (instead of early-returning) ensures the error flows
        // through recoverCatching for uniform error mapping.
        val activityContext = activityContextHolder.getActivity()
            ?: throw IllegalStateException("No active Activity — ensure ActivityContextHolder is registered in onStart()")

        val hashedNonce = sha256(rawNonce)

        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(com.anselmo.smartguia.data.BuildConfig.GOOGLE_WEB_CLIENT_ID)
            .setNonce(hashedNonce)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        // Suspends here while the system shows the Google account selector dialog.
        val response = credentialManager.getCredential(activityContext, request)
        val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(response.credential.data)

        // Temporary: use idToken as both UserId and session token.
        // When backend is available, the flow becomes:
        //   1. POST /auth/verify with idToken → backend returns { userId (sub), sessionToken }
        //   2. Store backend-issued sessionToken for HTTP auth
        //   3. Store backend-verified userId (sub claim) as the stable UserId
        val idToken = googleIdTokenCredential.idToken
        val user = AuthUser(
            id = UserId(idToken),
            email = googleIdTokenCredential.id,
            displayName = googleIdTokenCredential.displayName ?: googleIdTokenCredential.id,
        )
        persistSignIn(user, idToken)
        user
    }.recoverCatching { throwable ->
        throw when (throwable) {
            is GetCredentialCancellationException -> AuthError.Cancelled
            is NoCredentialException              -> AuthError.NoCredentialFound
            is AuthError                          -> throwable
            else                                 -> AuthError.Unknown(throwable)
        }
    }

    override suspend fun signInWithEmail(email: String, password: String): Result<AuthUser> =
        runCatching {
            val response = authApiService.login(LoginRequest(email, password))
            if (!response.isSuccessful) {
                throw when (response.code()) {
                    401 -> AuthError.InvalidCredentials
                    else -> AuthError.Unknown(RuntimeException("HTTP ${response.code()}"))
                }
            }
            val body = response.body()
                ?: throw AuthError.Unknown(RuntimeException("Empty response body"))
            val user = AuthUser(
                id = UserId(body.userId),
                email = body.email,
                displayName = body.displayName,
            )
            persistSignIn(user, body.sessionToken)
            user
        }.recoverCatching { throwable ->
            throw when (throwable) {
                is AuthError -> throwable
                is IOException -> AuthError.NetworkError(throwable)
                else -> AuthError.Unknown(throwable)
            }
        }

    override suspend fun register(name: String, email: String, password: String): Result<AuthUser> =
        runCatching {
            val response = authApiService.register(RegisterRequest(name, email, password))
            if (!response.isSuccessful) {
                throw when (response.code()) {
                    409 -> AuthError.EmailAlreadyInUse
                    422 -> AuthError.WeakPassword
                    else -> AuthError.Unknown(RuntimeException("HTTP ${response.code()}"))
                }
            }
            val body = response.body()
                ?: throw AuthError.Unknown(RuntimeException("Empty response body"))
            val user = AuthUser(
                id = UserId(body.userId),
                email = body.email,
                displayName = body.displayName,
            )
            persistSignIn(user, body.sessionToken)
            user
        }.recoverCatching { throwable ->
            throw when (throwable) {
                is AuthError -> throwable
                is IOException -> AuthError.NetworkError(throwable)
                else -> AuthError.Unknown(throwable)
            }
        }

    override suspend fun forgotPassword(email: String): Result<Unit> =
        runCatching {
            val response = authApiService.forgotPassword(ForgotPasswordRequest(email))
            if (!response.isSuccessful) {
                throw AuthError.Unknown(RuntimeException("HTTP ${response.code()}"))
            }
            val body = response.body()
            if (body?.success != true) {
                throw AuthError.Unknown(RuntimeException("Server returned success=false"))
            }
        }.recoverCatching { throwable ->
            throw when (throwable) {
                is AuthError -> throwable
                is IOException -> AuthError.NetworkError(throwable)
                else -> AuthError.Unknown(throwable)
            }
        }

    override suspend fun signOut() {
        dataStore.edit { prefs ->
            prefs.remove(KEY_USER_ID)
            prefs.remove(KEY_USER_EMAIL)
            prefs.remove(KEY_USER_DISPLAY_NAME)
            prefs.remove(KEY_SESSION_TOKEN)
        }
    }

    override suspend fun isSignedIn(): Boolean =
        dataStore.data.first()[KEY_USER_ID]?.isNotBlank() == true

    override suspend fun getCurrentUser(): AuthUser? {
        val prefs = dataStore.data.first()
        val userId = prefs[KEY_USER_ID]?.takeIf { it.isNotBlank() } ?: return null
        val email = prefs[KEY_USER_EMAIL] ?: return null
        val displayName = prefs[KEY_USER_DISPLAY_NAME] ?: email
        return runCatching {
            AuthUser(id = UserId(userId), email = email, displayName = displayName)
        }.getOrNull()
    }

    override suspend fun getSessionToken(): SessionToken? {
        val token = dataStore.data.first()[KEY_SESSION_TOKEN]?.takeIf { it.isNotBlank() }
            ?: return null
        return runCatching { SessionToken(token) }.getOrNull()
    }

    /**
     * Temporary: re-reads the persisted token (no actual refresh — backend not available).
     * Future: POST /auth/refresh or silently re-acquire Google credential.
     */
    override suspend fun refreshSessionToken(): SessionToken? = getSessionToken()

    /** Atomic write — user profile + session token in a single DataStore transaction. */
    private suspend fun persistSignIn(user: AuthUser, sessionToken: String) {
        dataStore.edit { prefs ->
            prefs[KEY_USER_ID] = user.id.value
            prefs[KEY_USER_EMAIL] = user.email
            prefs[KEY_USER_DISPLAY_NAME] = user.displayName
            prefs[KEY_SESSION_TOKEN] = sessionToken
        }
    }

    private fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
