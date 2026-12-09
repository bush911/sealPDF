package cn.sealpdf.app.core.share

import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FilenameSanitizer {

    private val secureRandom = SecureRandom()
    private const val HEX = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private val ILLEGAL_CHARS = Regex("[\\\\/:*?\"<>|\\p{Cntrl}]")

    fun buildOutputFilename(
        originalName: String,
        obfuscate: Boolean,
        customName: String? = null,
        extension: String = "pdf"
    ): String {
        val ext = extension.trim().trimStart('.').lowercase(Locale.US).ifBlank { "pdf" }
        val rawBase = when {
            !customName.isNullOrBlank() -> stripKnownExtension(customName.trim())
            obfuscate -> generateObfuscatedBase()
            else -> {
                val base = stripKnownExtension(originalName.trim())
                when {
                    ext == "sealpdf" && base.endsWith("_密匣") -> base
                    ext == "sealpdf" -> "${base}_密匣"
                    base.endsWith("_已加密") || base.endsWith("_sealed", ignoreCase = true) -> base
                    else -> "${base}_已加密"
                }
            }
        }

        val cleaned = rawBase
            .replace(ILLEGAL_CHARS, "_")
            .trim()
            .trim('.')
            .take(80)
            .ifBlank { generateObfuscatedBase() }

        return "$cleaned.$ext"
    }

    fun generateObfuscatedBase(): String {
        val date = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
        val suffix = buildString(4) {
            repeat(4) { append(HEX[secureRandom.nextInt(HEX.length)]) }
        }
        return "DOC_${date}_$suffix"
    }

    private fun stripKnownExtension(name: String): String {
        val lower = name.lowercase(Locale.US)
        return when {
            lower.endsWith(".sealpdf") -> name.dropLast(8)
            lower.endsWith(".pdf") -> name.dropLast(4)
            else -> name
        }
    }
}
