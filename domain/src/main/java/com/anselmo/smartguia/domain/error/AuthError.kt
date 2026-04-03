package com.anselmo.smartguia.domain.error

sealed class AuthError(message: String) : Exception(message) {

    // Suppress stack trace for expected user-facing outcomes —
    // they are not programming errors, so capturing a stack trace wastes allocation.
    data object Cancelled : AuthError("Sign-in cancelled by user") {
        override fun fillInStackTrace(): Throwable = this
    }

    data object NoCredentialFound : AuthError("No Google account found on this device") {
        override fun fillInStackTrace(): Throwable = this
    }

    data object InvalidCredentials : AuthError("Email ou senha incorretos") {
        override fun fillInStackTrace(): Throwable = this
    }

    data object EmailAlreadyInUse : AuthError("Este email já está cadastrado") {
        override fun fillInStackTrace(): Throwable = this
    }

    data object WeakPassword : AuthError("Senha muito fraca") {
        override fun fillInStackTrace(): Throwable = this
    }

    data class NetworkError(val originalCause: Throwable) : AuthError("Erro de conexão: ${originalCause.message}")

    // Unknown keeps its stack trace — it represents an unexpected failure.
    data class Unknown(val originalCause: Throwable) : AuthError("Unknown auth error: ${originalCause.message}")
}
