package com.anselmo.smartguia.data.dto

import com.google.gson.annotations.SerializedName

/** POST /auth/login */
data class LoginRequest(
    val email: String,
    val password: String,
)

/** POST /auth/register */
data class RegisterRequest(
    val name: String,
    val email: String,
    val password: String,
)

/** POST /auth/forgot-password */
data class ForgotPasswordRequest(
    val email: String,
)

/** POST /auth/verify (Google token exchange) */
data class VerifyGoogleRequest(
    val idToken: String,
    val nonce: String,
)

/** Shared response for login, register, and verify-google */
data class AuthResponse(
    @SerializedName("userId") val userId: String,
    val email: String,
    val displayName: String,
    val sessionToken: String,
    val expiresAt: Long,
)

/** Response for forgot-password */
data class ForgotPasswordResponse(
    val success: Boolean,
)
