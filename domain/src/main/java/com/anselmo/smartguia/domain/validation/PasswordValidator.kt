package com.anselmo.smartguia.domain.validation

object PasswordValidator {
    fun isValid(password: String): Boolean =
        password.length >= 8 && password.any { it.isLetter() } && password.any { it.isDigit() }
}
