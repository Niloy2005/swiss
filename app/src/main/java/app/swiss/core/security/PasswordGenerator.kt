package app.swiss.core.security

import java.security.SecureRandom
import java.util.Random
import kotlin.math.log2

enum class PasswordStrength(val label: String) {
    WEAK("Weak"),
    GOOD("Good"),
    STRONG("Strong"),
}

data class PasswordOptions(
    val length: Int = 20,
    val upper: Boolean = true,
    val lower: Boolean = true,
    val digits: Boolean = true,
    val symbols: Boolean = true,
)

class PasswordGenerator(
    private val random: Random = SecureRandom(),
) {
    fun generate(options: PasswordOptions): String {
        val sets = buildList {
            if (options.upper) add(UPPER)
            if (options.lower) add(LOWER)
            if (options.digits) add(DIGITS)
            if (options.symbols) add(SYMBOLS)
        }
        require(sets.isNotEmpty()) { "At least one character set must be enabled" }
        val length = options.length.coerceIn(8, 64)
        val combined = sets.joinToString("")

        val chars = CharArray(length)
        var idx = 0
        for (set in sets) {
            if (idx < length) {
                chars[idx++] = set[random.nextInt(set.length)]
            }
        }
        while (idx < length) {
            chars[idx++] = combined[random.nextInt(combined.length)]
        }

        // Fisher-Yates shuffle
        for (i in chars.lastIndex downTo 1) {
            val j = random.nextInt(i + 1)
            val tmp = chars[i]
            chars[i] = chars[j]
            chars[j] = tmp
        }
        return String(chars)
    }

    fun entropyBits(options: PasswordOptions): Double {
        val poolSize = (if (options.upper) UPPER.length else 0) +
            (if (options.lower) LOWER.length else 0) +
            (if (options.digits) DIGITS.length else 0) +
            (if (options.symbols) SYMBOLS.length else 0)
        if (poolSize <= 1) return 0.0
        return options.length.coerceIn(8, 64) * log2(poolSize.toDouble())
    }

    fun strength(options: PasswordOptions): PasswordStrength {
        val bits = entropyBits(options)
        return when {
            bits < 50.0 -> PasswordStrength.WEAK
            bits < 80.0 -> PasswordStrength.GOOD
            else -> PasswordStrength.STRONG
        }
    }

    companion object {
        const val UPPER = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
        const val LOWER = "abcdefghijklmnopqrstuvwxyz"
        const val DIGITS = "0123456789"
        const val SYMBOLS = "!@#$%^&*()-_=+[]{}|;:,.<>?"
    }
}
