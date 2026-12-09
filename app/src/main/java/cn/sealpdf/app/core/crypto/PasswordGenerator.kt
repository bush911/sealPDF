package cn.sealpdf.app.core.crypto

import java.security.SecureRandom
import kotlin.math.log2

enum class PasswordPreset(
    val title: String,
    val subtitle: String
) {
    READABLE_GROUPS("易读分组", "如 K7mP-4xNq-9vRt，方便电话口述"),
    ALPHANUMERIC("高强字母数字", "14 位无歧义大小写与数字"),
    FULL_SYMBOL("极强含符号", "16 位含特殊符号，最高抗破解")
}

enum class PasswordStrengthLevel(val label: String, val score: Float) {
    EMPTY("未设置", 0f),
    WEAK("偏弱", 0.25f),
    FAIR("中等", 0.50f),
    STRONG("强", 0.78f),
    EXCELLENT("极强", 1.0f)
}

data class PasswordStrengthReport(
    val level: PasswordStrengthLevel,
    val entropyBits: Double,
    val hint: String
)

/**
 * Cryptographically secure offline password generator & entropy evaluator.
 */
object PasswordGenerator {

    private val secureRandom = SecureRandom()

    // Unambiguous character sets (excludes 0/O/o, 1/l/I to prevent phone/chat transcription typos)
    private const val UPPER = "ABCDEFGHJKLMNPQRSTUVWXYZ"
    private const val LOWER = "abcdefghijkmnpqrstuvwxyz"
    private const val DIGITS = "23456789"
    private const val SYMBOLS = "!@#\$%&*+-=?"
    private const val ALPHANUM_POOL = UPPER + LOWER + DIGITS
    private const val FULL_POOL = UPPER + LOWER + DIGITS + SYMBOLS

    fun generate(preset: PasswordPreset): String {
        return when (preset) {
            PasswordPreset.READABLE_GROUPS -> {
                // 3 groups x 4 chars (12 random chars from 55-char unambiguous pool ≈ 69.4 bits)
                (1..3).joinToString("-") {
                    buildString(4) {
                        repeat(4) { append(ALPHANUM_POOL[secureRandom.nextInt(ALPHANUM_POOL.length)]) }
                    }
                }
            }

            PasswordPreset.ALPHANUMERIC -> {
                generateGuaranteed(
                    length = 14,
                    requiredPools = listOf(UPPER, LOWER, DIGITS),
                    fullPool = ALPHANUM_POOL
                )
            }

            PasswordPreset.FULL_SYMBOL -> {
                generateGuaranteed(
                    length = 16,
                    requiredPools = listOf(UPPER, LOWER, DIGITS, SYMBOLS),
                    fullPool = FULL_POOL
                )
            }
        }
    }

    /**
     * Generates a 32-character cryptographic random Owner Password isolated from User Password.
     */
    fun generateInternalOwnerPassword(): String {
        return generateGuaranteed(
            length = 32,
            requiredPools = listOf(UPPER, LOWER, DIGITS, SYMBOLS),
            fullPool = FULL_POOL
        )
    }

    private fun generateGuaranteed(
        length: Int,
        requiredPools: List<String>,
        fullPool: String
    ): String {
        val chars = CharArray(length)
        requiredPools.forEachIndexed { idx, pool ->
            chars[idx] = pool[secureRandom.nextInt(pool.length)]
        }
        for (i in requiredPools.size until length) {
            chars[i] = fullPool[secureRandom.nextInt(fullPool.length)]
        }
        // Fisher-Yates shuffle with SecureRandom
        for (i in chars.lastIndex downTo 1) {
            val j = secureRandom.nextInt(i + 1)
            val tmp = chars[i]
            chars[i] = chars[j]
            chars[j] = tmp
        }
        val result = String(chars)
        chars.fill('\u0000')
        return result
    }

    fun evaluateStrength(password: String): PasswordStrengthReport {
        if (password.isEmpty()) {
            return PasswordStrengthReport(
                level = PasswordStrengthLevel.EMPTY,
                entropyBits = 0.0,
                hint = "请输入打开口令，建议 8 位以上包含字母与数字"
            )
        }

        var hasLower = false
        var hasUpper = false
        var hasDigit = false
        var hasSymbol = false
        var hasNonAscii = false

        for (c in password) {
            when {
                c in 'a'..'z' -> hasLower = true
                c in 'A'..'Z' -> hasUpper = true
                c in '0'..'9' -> hasDigit = true
                c.code > 127 -> hasNonAscii = true
                else -> hasSymbol = true
            }
        }

        var poolSize = 0
        if (hasLower) poolSize += 26
        if (hasUpper) poolSize += 26
        if (hasDigit) poolSize += 10
        if (hasSymbol) poolSize += 32
        if (hasNonAscii) poolSize += 64

        val uniqueChars = password.toSet().size
        val repetitionFactor = if (password.length > 0) {
            (uniqueChars.toDouble() / password.length.toDouble()).coerceIn(0.35, 1.0)
        } else {
            1.0
        }

        val rawEntropy = if (poolSize > 1) password.length * log2(poolSize.toDouble()) else 0.0
        val effectiveEntropy = rawEntropy * (0.5 + 0.5 * repetitionFactor)

        return when {
            password.length < 6 || effectiveEntropy < 28.0 -> PasswordStrengthReport(
                level = PasswordStrengthLevel.WEAK,
                entropyBits = effectiveEntropy,
                hint = "口令较短或过于简单，容易被离线暴力破解"
            )

            effectiveEntropy < 46.0 -> PasswordStrengthReport(
                level = PasswordStrengthLevel.FAIR,
                entropyBits = effectiveEntropy,
                hint = "中等强度，建议增加至 10 位以上或混用大小写"
            )

            effectiveEntropy < 66.0 -> PasswordStrengthReport(
                level = PasswordStrengthLevel.STRONG,
                entropyBits = effectiveEntropy,
                hint = "高强度口令，可有效抵御离线破解"
            )

            else -> PasswordStrengthReport(
                level = PasswordStrengthLevel.EXCELLENT,
                entropyBits = effectiveEntropy,
                hint = "极强口令（约 ${effectiveEntropy.toInt()} bit 熵），安全性极佳"
            )
        }
    }
}
