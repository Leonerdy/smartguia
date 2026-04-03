package com.anselmo.smartguia.data.network

import com.anselmo.smartguia.data.dto.AuthResponse
import com.anselmo.smartguia.data.dto.ForgotPasswordRequest
import com.anselmo.smartguia.data.dto.ForgotPasswordResponse
import com.anselmo.smartguia.data.dto.LoginRequest
import com.anselmo.smartguia.data.dto.RegisterRequest
import com.anselmo.smartguia.data.dto.VerifyGoogleRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

/**
 * Retrofit interface for the SmartGuia backend auth endpoints.
 *
 * Login/register/forgot-password do NOT require Authorization header.
 * Verify-google exchanges the Google ID token for a backend session token.
 */
interface AuthApiService {

    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): Response<AuthResponse>

    @POST("auth/register")
    suspend fun register(@Body request: RegisterRequest): Response<AuthResponse>

    @POST("auth/forgot-password")
    suspend fun forgotPassword(@Body request: ForgotPasswordRequest): Response<ForgotPasswordResponse>

    @POST("auth/verify")
    suspend fun verifyGoogleToken(@Body request: VerifyGoogleRequest): Response<AuthResponse>
}
