package com.example.ui.util

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoseDanger

enum class StrengthLevel(val title: String, val color: Color) {
    WEAK("Слабый", RoseDanger),
    FAIR("Средний", AmberWarning),
    STRONG("Надёжный", EmeraldSuccess),
    EXCELLENT("Отличный", Color(0xFF22D3EE))
}

data class StrengthResult(
    val level: StrengthLevel,
    val score: Int, // 0 to 100
    val feedback: String
)

object PasswordUtils {

    fun calculateStrength(password: String): StrengthResult {
        if (password.isEmpty()) {
            return StrengthResult(StrengthLevel.WEAK, 0, "Введите пароль")
        }

        var score = 0
        if (password.length >= 8) score += 20
        if (password.length >= 12) score += 20
        if (password.length >= 16) score += 10

        if (password.any { it.isUpperCase() }) score += 15
        if (password.any { it.isLowerCase() }) score += 10
        if (password.any { it.isDigit() }) score += 15
        if (password.any { "!@#$%^&*()_+-=[]{}|;:,.<>?".contains(it) }) score += 10

        val level = when {
            score >= 80 -> StrengthLevel.EXCELLENT
            score >= 60 -> StrengthLevel.STRONG
            score >= 40 -> StrengthLevel.FAIR
            else -> StrengthLevel.WEAK
        }

        val feedback = when (level) {
            StrengthLevel.EXCELLENT -> "Максимальный уровень защиты!"
            StrengthLevel.STRONG -> "Хороший пароль, устойчив к подбору"
            StrengthLevel.FAIR -> "Добавьте спецсимволы и цифры"
            StrengthLevel.WEAK -> "Слишком короткий или простой пароль"
        }

        return StrengthResult(level, score.coerceIn(0, 100), feedback)
    }

    fun generatePassword(
        length: Int = 16,
        useUpper: Boolean = true,
        useLower: Boolean = true,
        useDigits: Boolean = true,
        useSymbols: Boolean = true
    ): String {
        val upperChars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
        val lowerChars = "abcdefghijklmnopqrstuvwxyz"
        val digitChars = "0123456789"
        val symbolChars = "!@#$%^&*()_+-=[]{}|;:,.<>?"

        val charPool = StringBuilder().apply {
            if (useUpper) append(upperChars)
            if (useLower) append(lowerChars)
            if (useDigits) append(digitChars)
            if (useSymbols) append(symbolChars)
        }.toString()

        if (charPool.isEmpty()) return "Password123!"

        val result = StringBuilder()
        val random = java.security.SecureRandom()

        // Ensure at least one char from each enabled group
        if (useUpper) result.append(upperChars[random.nextInt(upperChars.length)])
        if (useLower) result.append(lowerChars[random.nextInt(lowerChars.length)])
        if (useDigits) result.append(digitChars[random.nextInt(digitChars.length)])
        if (useSymbols) result.append(symbolChars[random.nextInt(symbolChars.length)])

        while (result.length < length) {
            result.append(charPool[random.nextInt(charPool.length)])
        }

        // Shuffle the result
        val charArray = result.toString().toCharArray()
        for (i in charArray.indices) {
            val j = random.nextInt(charArray.size)
            val temp = charArray[i]
            charArray[i] = charArray[j]
            charArray[j] = temp
        }

        return String(charArray)
    }
}
