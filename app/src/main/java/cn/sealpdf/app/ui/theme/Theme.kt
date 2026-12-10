package cn.sealpdf.app.ui.theme

import android.app.Activity
import android.content.Context
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import cn.sealpdf.app.data.AppLanguage
import cn.sealpdf.app.data.ThemeColor
import cn.sealpdf.app.data.ThemeMode
import cn.sealpdf.app.ui.i18n.LocalSealStrings
import cn.sealpdf.app.ui.i18n.SealStrings

data class SealSemanticPalette(
    val isDark: Boolean,
    val iconCircleBg: Color,
    val cardAccentWash: Color,
    val warningBg: Color,
    val warningFg: Color,
    val successBg: Color,
    val successFg: Color
)

val LocalSealPalette = staticCompositionLocalOf {
    SealSemanticPalette(
        isDark = false,
        iconCircleBg = Color(0xFFF1F4F6),
        cardAccentWash = Color(0x14059669),
        warningBg = Color(0xFFFEF3C7),
        warningFg = Color(0xFF92400E),
        successBg = Color(0xFFD1FAE5),
        successFg = Color(0xFF065F46)
    )
}

val SealExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

fun buildSealColorScheme(
    context: Context,
    isDark: Boolean,
    themeColor: ThemeColor
): ColorScheme {
    val accent = SEAL_PRESET_ACCENTS.firstOrNull { it.themeColor == themeColor }
        ?: SEAL_PRESET_ACCENTS.first()

    val primary: Color
    val onPrimary: Color
    val primaryContainer: Color
    val onPrimaryContainer: Color
    val secondary: Color
    val tertiary: Color

    if (themeColor == ThemeColor.DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val dyn = if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        primary = dyn.primary
        onPrimary = dyn.onPrimary
        primaryContainer = dyn.primaryContainer
        onPrimaryContainer = dyn.onPrimaryContainer
        secondary = dyn.secondary
        tertiary = dyn.tertiary
    } else if (isDark) {
        primary = accent.darkPrimary
        onPrimary = Color.White
        primaryContainer = accent.darkPrimaryContainer
        onPrimaryContainer = accent.darkOnPrimaryContainer
        secondary = accent.darkPrimary
        tertiary = Color(0xFFF59E0B)
    } else {
        primary = accent.lightPrimary
        onPrimary = Color.White
        primaryContainer = accent.lightPrimaryContainer
        onPrimaryContainer = accent.lightOnPrimaryContainer
        secondary = accent.lightPrimary
        tertiary = Color(0xFFD97706)
    }

    return if (isDark) {
        darkColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = Color(0xFF0B0F0E),
            secondaryContainer = Color(0xFF1F262B),
            onSecondaryContainer = Color(0xFFE2E8F0),
            tertiary = tertiary,
            onTertiary = Color(0xFF331900),
            tertiaryContainer = Color(0xFF422006),
            onTertiaryContainer = Color(0xFFFDE68A),
            background = Color(0xFF0A0D0F),
            onBackground = Color(0xFFF8FAFC),
            surface = Color(0xFF151A1E),
            onSurface = Color(0xFFF1F5F9),
            surfaceVariant = Color(0xFF1F262B),
            onSurfaceVariant = Color(0xFF94A3B8),
            surfaceTint = primary,
            surfaceBright = Color(0xFF283037),
            surfaceDim = Color(0xFF080A0C),
            surfaceContainerLowest = Color(0xFF07090B),
            surfaceContainerLow = Color(0xFF151A1E),
            surfaceContainer = Color(0xFF151A1E),
            surfaceContainerHigh = Color(0xFF1F262B),
            surfaceContainerHighest = Color(0xFF283138),
            inverseSurface = Color(0xFFF1F5F9),
            inverseOnSurface = Color(0xFF151A1E),
            inversePrimary = accent.lightPrimary,
            outline = Color(0xFF2D373E),
            outlineVariant = Color(0xFF242C32),
            error = Color(0xFFF87171),
            onError = Color(0xFF450A0A),
            errorContainer = Color(0xFF450A0A),
            onErrorContainer = Color(0xFFFCA5A5)
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFEEF1F4),
            onSecondaryContainer = Color(0xFF1E293B),
            tertiary = tertiary,
            onTertiary = Color.White,
            tertiaryContainer = Color(0xFFFEF3C7),
            onTertiaryContainer = Color(0xFF92400E),
            background = Color(0xFFF3F5F5),
            onBackground = Color(0xFF111827),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF111827),
            surfaceVariant = Color(0xFFEEF1F4),
            onSurfaceVariant = Color(0xFF64748B),
            surfaceTint = primary,
            surfaceBright = Color(0xFFFFFFFF),
            surfaceDim = Color(0xFFE5E9EC),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFFFFFFF),
            surfaceContainer = Color(0xFFFFFFFF),
            surfaceContainerHigh = Color(0xFFEEF1F4),
            surfaceContainerHighest = Color(0xFFE5E9EC),
            inverseSurface = Color(0xFF151A1E),
            inverseOnSurface = Color(0xFFF1F5F9),
            inversePrimary = accent.darkPrimary,
            outline = Color(0xFFD1D5DB),
            outlineVariant = Color(0xFFEAECEF),
            error = Color(0xFFDC2626),
            onError = Color.White,
            errorContainer = Color(0xFFFEE2E2),
            onErrorContainer = Color(0xFF991B1B)
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SealPdfTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    themeColor: ThemeColor = ThemeColor.EMERALD,
    language: AppLanguage = AppLanguage.SYSTEM,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val strings = SealStrings.resolve(language)
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = buildSealColorScheme(
        context = context,
        isDark = isDark,
        themeColor = themeColor
    )

    val semantic = if (isDark) {
        SealSemanticPalette(
            isDark = true,
            iconCircleBg = Color(0xFF1F262B),
            cardAccentWash = colorScheme.primary.copy(alpha = 0.12f),
            warningBg = Color(0xFF422006),
            warningFg = Color(0xFFFDE68A),
            successBg = Color(0xFF064E3B),
            successFg = Color(0xFF6EE7B7)
        )
    } else {
        SealSemanticPalette(
            isDark = false,
            iconCircleBg = Color(0xFFF1F4F6),
            cardAccentWash = colorScheme.primary.copy(alpha = 0.08f),
            warningBg = Color(0xFFFEF3C7),
            warningFg = Color(0xFF92400E),
            successBg = Color(0xFFD1FAE5),
            successFg = Color(0xFF065F46)
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.setDecorFitsSystemWindows(window, false)
            @Suppress("DEPRECATION")
            window.statusBarColor = Color.Transparent.toArgb()
            @Suppress("DEPRECATION")
            window.navigationBarColor = Color.Transparent.toArgb()
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !isDark
            controller.isAppearanceLightNavigationBars = !isDark
        }
    }

    CompositionLocalProvider(
        LocalSealPalette provides semantic,
        LocalSealStrings provides strings
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = MotionScheme.expressive(),
            shapes = SealExpressiveShapes,
            typography = SealTypography,
            content = content
        )
    }
}
