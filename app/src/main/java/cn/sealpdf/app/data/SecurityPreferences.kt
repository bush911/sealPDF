package cn.sealpdf.app.data

import android.content.Context
import cn.sealpdf.app.core.crypto.EncryptionAlgorithm
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode(val key: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark")
}

enum class ThemeColor(val key: String, val label: String) {
    DYNAMIC("dynamic", "动态取色"),
    EMERALD("emerald", "翡翠绿"),
    BLUE("blue", "科技蓝"),
    VIOLET("violet", "极光紫"),
    ROSE("rose", "玫瑰红"),
    AMBER("amber", "琥珀金"),
    SLATE("slate", "静谧灰")
}

data class SecuritySettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val themeColor: ThemeColor = ThemeColor.EMERALD,
    val defaultAlgorithm: EncryptionAlgorithm = EncryptionAlgorithm.AES_256,
    val flagSecureEnabled: Boolean = true,
    val stripMetadataByDefault: Boolean = true,
    val obfuscateFilenameByDefault: Boolean = false,
    val autoCleanOnStartup: Boolean = true
)

class SecurityPreferences(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREF_NAME,
        Context.MODE_PRIVATE
    )

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<SecuritySettings> = _settings.asStateFlow()

    private fun load(): SecuritySettings {
        val themeModeName = prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)
        val themeMode = runCatching { ThemeMode.valueOf(themeModeName!!) }.getOrDefault(ThemeMode.SYSTEM)

        val themeColorName = prefs.getString(KEY_THEME_COLOR, ThemeColor.EMERALD.name)
        val themeColor = runCatching { ThemeColor.valueOf(themeColorName!!) }.getOrDefault(ThemeColor.EMERALD)

        val algoName = prefs.getString(KEY_ALGORITHM, EncryptionAlgorithm.AES_256.name)
        val algo = runCatching {
            EncryptionAlgorithm.valueOf(algoName ?: EncryptionAlgorithm.AES_256.name)
        }.getOrDefault(EncryptionAlgorithm.AES_256)

        return SecuritySettings(
            themeMode = themeMode,
            themeColor = themeColor,
            defaultAlgorithm = algo,
            flagSecureEnabled = prefs.getBoolean(KEY_FLAG_SECURE, true),
            stripMetadataByDefault = prefs.getBoolean(KEY_STRIP_METADATA, true),
            obfuscateFilenameByDefault = prefs.getBoolean(KEY_OBFUSCATE_NAME, false),
            autoCleanOnStartup = prefs.getBoolean(KEY_AUTO_CLEAN, true)
        )
    }

    fun update(transform: (SecuritySettings) -> SecuritySettings) {
        val next = transform(_settings.value)
        _settings.value = next
        prefs.edit()
            .putString(KEY_THEME_MODE, next.themeMode.name)
            .putString(KEY_THEME_COLOR, next.themeColor.name)
            .putString(KEY_ALGORITHM, next.defaultAlgorithm.name)
            .putBoolean(KEY_FLAG_SECURE, next.flagSecureEnabled)
            .putBoolean(KEY_STRIP_METADATA, next.stripMetadataByDefault)
            .putBoolean(KEY_OBFUSCATE_NAME, next.obfuscateFilenameByDefault)
            .putBoolean(KEY_AUTO_CLEAN, next.autoCleanOnStartup)
            .apply()
    }

    companion object {
        private const val PREF_NAME = "sealpdf_security_prefs"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_THEME_COLOR = "theme_color"
        private const val KEY_ALGORITHM = "default_algorithm"
        private const val KEY_FLAG_SECURE = "flag_secure"
        private const val KEY_STRIP_METADATA = "strip_metadata_default"
        private const val KEY_OBFUSCATE_NAME = "obfuscate_filename_default"
        private const val KEY_AUTO_CLEAN = "auto_clean_startup"
    }
}
