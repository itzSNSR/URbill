package com.snsr.urbill.ui

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.snsr.urbill.R

enum class ThemeMode { LIGHT, DARK, SYSTEM, AMOLED }

enum class Accent(
    val label: String,
    val light: Long,
    val dark: Long,
    val softLight: Long,
    val softDark: Long
) {
    GREEN("Leaf green", 0xFF1F6B4E, 0xFF74CFA3, 0xFFE1F1E6, 0xFF1B4735),
    TEAL("Lagoon teal", 0xFF0B686D, 0xFF7BD3D8, 0xFFDDF1F2, 0xFF12484B),
    INDIGO("Indigo", 0xFF4453A8, 0xFFB9C2FF, 0xFFE6E8FF, 0xFF2A356F),
    PLUM("Plum", 0xFF8A4579, 0xFFF0A8DE, 0xFFFBE4F4, 0xFF552A4B),
    TERRACOTTA("Terracotta", 0xFF9A4A24, 0xFFF6B08C, 0xFFFCE6DA, 0xFF5E2E16)
}

data class UrbColors(
    val bg: Color,
    val surface: Color,
    val surface2: Color,
    val surface3: Color,
    val line: Color,
    val ink: Color,
    val ink2: Color,
    val ink3: Color,
    val primary: Color,
    val onPrimary: Color,
    val primarySoft: Color,
    val onPrimarySoft: Color,
    val danger: Color,
    val dangerSoft: Color,
    val warn: Color,
    val warnSoft: Color,
    val info: Color,
    val infoSoft: Color,
    val dark: Boolean,
    val amoled: Boolean
) {
    fun pastel(key: String): Color {
        val hex = when {
            key.startsWith("#") -> key
            dark -> com.snsr.urbill.model.COLOR_HEX_DARK[key]
            else -> com.snsr.urbill.model.COLOR_HEX[key]
        } ?: "#FFFFFF"
        return Color(android.graphics.Color.parseColor(hex))
    }

    /** Ink colour for text on a pastel or custom colour. */
    fun inkOn(key: String): Color {
        if (key.startsWith("#")) {
            return if (com.snsr.urbill.model.luminance(key) > 0.33) Color(0xFF17211B) else Color.White
        }
        return ink
    }
}

val LocalUrb = staticCompositionLocalOf {
    UrbColors(
        bg = Color(0xFFF5F7F2), surface = Color.White, surface2 = Color(0xFFEEF2EB),
        surface3 = Color(0xFFE3E9DE), line = Color(0xFFE1E7DC), ink = Color(0xFF17211B),
        ink2 = Color(0xFF4D5B52), ink3 = Color(0xFF7C8A80), primary = Color(0xFF1F6B4E),
        onPrimary = Color.White, primarySoft = Color(0xFFE1F1E6), onPrimarySoft = Color(0xFF10402E),
        danger = Color(0xFFB3261E), dangerSoft = Color(0xFFFBEBE9), warn = Color(0xFF8A5A00),
        warnSoft = Color(0xFFFFF5DB), info = Color(0xFF2A5EA8), infoSoft = Color(0xFFEAF2FF),
        dark = false, amoled = false
    )
}

fun buildColors(mode: ThemeMode, accent: Accent, systemDark: Boolean): UrbColors {
    val dark = when (mode) {
        ThemeMode.DARK, ThemeMode.AMOLED -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> systemDark
    }
    val amoled = mode == ThemeMode.AMOLED
    val primary = Color(if (dark) accent.dark else accent.light)
    val primarySoft = Color(if (dark) accent.softDark else accent.softLight)
    return if (!dark) {
        UrbColors(
            bg = Color(0xFFF5F7F2), surface = Color.White, surface2 = Color(0xFFEEF2EB),
            surface3 = Color(0xFFE3E9DE), line = Color(0xFFE1E7DC), ink = Color(0xFF17211B),
            ink2 = Color(0xFF4D5B52), ink3 = Color(0xFF7C8A80),
            primary = primary, onPrimary = Color.White,
            primarySoft = primarySoft,
            onPrimarySoft = if (accent == Accent.GREEN) Color(0xFF10402E) else Color(0xFF17211B),
            danger = Color(0xFFB3261E), dangerSoft = Color(0xFFFBEBE9),
            warn = Color(0xFF8A5A00), warnSoft = Color(0xFFFFF5DB),
            info = Color(0xFF2A5EA8), infoSoft = Color(0xFFEAF2FF),
            dark = false, amoled = false
        )
    } else {
        UrbColors(
            bg = if (amoled) Color.Black else Color(0xFF0F1310),
            surface = if (amoled) Color(0xFF0A0C0A) else Color(0xFF171C18),
            surface2 = if (amoled) Color(0xFF141714) else Color(0xFF1F2621),
            surface3 = if (amoled) Color(0xFF1D211D) else Color(0xFF2A322B),
            line = if (amoled) Color(0xFF2A2F2A) else Color(0xFF313A32),
            ink = Color(0xFFE9EEE8), ink2 = Color(0xFFAEB9B0), ink3 = Color(0xFF7E8B80),
            primary = primary, onPrimary = if (dark && accent == Accent.GREEN) Color(0xFF04321F) else Color(0xFF07130D),
            primarySoft = primarySoft, onPrimarySoft = Color(0xFFCDEBD8),
            danger = Color(0xFFFFB4AB), dangerSoft = Color(0xFF40211D),
            warn = Color(0xFFF2C368), warnSoft = Color(0xFF3C2F14),
            info = Color(0xFFA6C6FF), infoSoft = Color(0xFF1B2C45),
            dark = true, amoled = amoled
        )
    }
}

/** Inter is bundled with the app (SIL Open Font License). */
val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold)
)

fun moneyStyle(size: Int, weight: FontWeight = FontWeight.SemiBold) = TextStyle(
    fontFamily = Inter,
    fontWeight = weight,
    fontSize = size.sp,
    fontFeatureSettings = "tnum"
)

private val UrbShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp)
)

private fun t(size: Int, weight: FontWeight, line: Int, tracking: Double = 0.0) = TextStyle(
    fontFamily = Inter,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = tracking.sp,
    platformStyle = PlatformTextStyle(includeFontPadding = false)
)

private val UrbType = Typography(
    displayLarge = t(34, FontWeight.SemiBold, 40, -0.4),
    headlineLarge = t(26, FontWeight.SemiBold, 32, -0.3),
    headlineMedium = t(23, FontWeight.SemiBold, 29, -0.2),
    titleLarge = t(18, FontWeight.SemiBold, 24, -0.1),
    titleMedium = t(16, FontWeight.Medium, 22),
    bodyLarge = t(15, FontWeight.Normal, 22),
    bodyMedium = t(14, FontWeight.Normal, 20),
    bodySmall = t(12, FontWeight.Normal, 17),
    labelLarge = t(14, FontWeight.Medium, 18),
    labelMedium = t(12, FontWeight.Medium, 16),
    labelSmall = t(11, FontWeight.Medium, 14)
)

@Composable
fun UrbillTheme(mode: ThemeMode, accent: Accent, content: @Composable () -> Unit) {
    val systemDark = isSystemInDarkTheme()
    val colors = buildColors(mode, accent, systemDark)
    val scheme = if (colors.dark) {
        darkColorScheme(
            primary = colors.primary, onPrimary = colors.onPrimary,
            primaryContainer = colors.primarySoft, onPrimaryContainer = colors.onPrimarySoft,
            background = colors.bg, onBackground = colors.ink,
            surface = colors.surface, onSurface = colors.ink,
            surfaceVariant = colors.surface2, onSurfaceVariant = colors.ink2,
            outline = colors.line, error = colors.danger
        )
    } else {
        lightColorScheme(
            primary = colors.primary, onPrimary = colors.onPrimary,
            primaryContainer = colors.primarySoft, onPrimaryContainer = colors.onPrimarySoft,
            background = colors.bg, onBackground = colors.ink,
            surface = colors.surface, onSurface = colors.ink,
            surfaceVariant = colors.surface2, onSurfaceVariant = colors.ink2,
            outline = colors.line, error = colors.danger
        )
    }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = android.graphics.Color.TRANSPARENT
                window.navigationBarColor = android.graphics.Color.TRANSPARENT
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !colors.dark
                    isAppearanceLightNavigationBars = !colors.dark
                }
            }
        }
    }
    CompositionLocalProvider(LocalUrb provides colors) {
        MaterialTheme(colorScheme = scheme, shapes = UrbShapes, typography = UrbType, content = content)
    }
}

val Color.argb: Int get() = this.toArgb()
