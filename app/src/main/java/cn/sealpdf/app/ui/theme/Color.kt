package cn.sealpdf.app.ui.theme

import androidx.compose.ui.graphics.Color
import cn.sealpdf.app.data.ThemeColor

data class SealAccentSpec(
    val themeColor: ThemeColor,
    val swatchColor: Color,
    val lightPrimary: Color,
    val lightPrimaryContainer: Color,
    val lightOnPrimaryContainer: Color,
    val darkPrimary: Color,
    val darkPrimaryContainer: Color,
    val darkOnPrimaryContainer: Color
)

/**
 * Curated accent palette aligned with BioUnlock's Material 3 design language.
 */
val SEAL_PRESET_ACCENTS: List<SealAccentSpec> = listOf(
    SealAccentSpec(
        themeColor = ThemeColor.EMERALD,
        swatchColor = Color(0xFF059669),
        lightPrimary = Color(0xFF059669),
        lightPrimaryContainer = Color(0xFFD1FAE5),
        lightOnPrimaryContainer = Color(0xFF065F46),
        darkPrimary = Color(0xFF10B981),
        darkPrimaryContainer = Color(0xFF064E3B),
        darkOnPrimaryContainer = Color(0xFFA7F3D0)
    ),
    SealAccentSpec(
        themeColor = ThemeColor.BLUE,
        swatchColor = Color(0xFF2563EB),
        lightPrimary = Color(0xFF2563EB),
        lightPrimaryContainer = Color(0xFFDBEAFE),
        lightOnPrimaryContainer = Color(0xFF1E40AF),
        darkPrimary = Color(0xFF3B82F6),
        darkPrimaryContainer = Color(0xFF1E3A8A),
        darkOnPrimaryContainer = Color(0xFFBFDBFE)
    ),
    SealAccentSpec(
        themeColor = ThemeColor.VIOLET,
        swatchColor = Color(0xFF7C3AED),
        lightPrimary = Color(0xFF7C3AED),
        lightPrimaryContainer = Color(0xFFEDE9FE),
        lightOnPrimaryContainer = Color(0xFF5B21B6),
        darkPrimary = Color(0xFFA78BFA),
        darkPrimaryContainer = Color(0xFF4C1D95),
        darkOnPrimaryContainer = Color(0xFFDDD6FE)
    ),
    SealAccentSpec(
        themeColor = ThemeColor.ROSE,
        swatchColor = Color(0xFFE11D48),
        lightPrimary = Color(0xFFE11D48),
        lightPrimaryContainer = Color(0xFFFFE4E6),
        lightOnPrimaryContainer = Color(0xFF9F1239),
        darkPrimary = Color(0xFFFB7185),
        darkPrimaryContainer = Color(0xFF881337),
        darkOnPrimaryContainer = Color(0xFFFECDD3)
    ),
    SealAccentSpec(
        themeColor = ThemeColor.AMBER,
        swatchColor = Color(0xFFD97706),
        lightPrimary = Color(0xFFD97706),
        lightPrimaryContainer = Color(0xFFFEF3C7),
        lightOnPrimaryContainer = Color(0xFF92400E),
        darkPrimary = Color(0xFFF59E0B),
        darkPrimaryContainer = Color(0xFF78350F),
        darkOnPrimaryContainer = Color(0xFFFDE68A)
    ),
    SealAccentSpec(
        themeColor = ThemeColor.SLATE,
        swatchColor = Color(0xFF475569),
        lightPrimary = Color(0xFF475569),
        lightPrimaryContainer = Color(0xFFE2E8F0),
        lightOnPrimaryContainer = Color(0xFF1E293B),
        darkPrimary = Color(0xFF94A3B8),
        darkPrimaryContainer = Color(0xFF334155),
        darkOnPrimaryContainer = Color(0xFFF1F5F9)
    )
)

// Semantic status accents
val StrengthWeakColor = Color(0xFFDC2626)
val StrengthFairColor = Color(0xFFD97706)
val StrengthStrongColor = Color(0xFF059669)
val StrengthExcellentColor = Color(0xFF15803D)
