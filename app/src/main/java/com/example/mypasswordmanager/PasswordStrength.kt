package com.example.mypasswordmanager

import androidx.annotation.ColorInt

data class PasswordStrength(
    val progress: Int,
    @ColorInt val color: Int,
    val label: String,
)

object PasswordStrengthEvaluator {

    fun evaluate(password: String): PasswordStrength {
        val hasDigit = password.any { it.isDigit() }
        val hasUpper = password.any { it.isUpperCase() }
        val hasSpecial = password.any { !it.isLetterOrDigit() }

        return when {
            password.length >= 12 && hasUpper && hasSpecial ->
                PasswordStrength(100, 0xFF2E7D32.toInt(), "Strong")
            password.length >= 8 && hasDigit ->
                PasswordStrength(60, 0xFFFFB74D.toInt(), "Medium")
            password.length < 6 ->
                PasswordStrength(20, 0xFFC62828.toInt(), "Weak")
            else ->
                PasswordStrength(35, 0xFFC62828.toInt(), "Weak")
        }
    }
}
