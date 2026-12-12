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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

enum class ThemeMode { LIGHT, DARK, SYSTEM, AMOLED }

enum class Accent(
    val label: String,
    val light: Long,
    val dark: Long,
    val softLight: Long,
    val softDark: Long
) {
    GREEN("Leaf green", 0xFF246B50, 0xFF8BD5B0, 0xFFD4EAD9, 0xFF1D4C39),
    TEAL("Lagoon teal", 0xFF00696E, 0xFF80D4D9, 0xFFCDEDEE, 0xFF124B4E),
    INDIGO("Indigo", 0xFF4355B9, 0xFFBAC3FF, 0xFFDEE0FF, 0xFF2B3A8A),
    PLUM("Plum", 0xFF8E4585, 0xFFFFAAF0, 0xFFFFD7F3, 0xFF5E2557),
    TERRACOTTA("Terracotta", 0xFF9C4A23, 0xFFFFB693, 0xFFFFDBCC, 0xFF6B2F12)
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
            return if (com.snsr.urbill.model.luminance(key) > 0.33) Color(0xFF202420) else Color.White
        }
        return ink
    }
}

val LocalUrb = staticCompositionLocalOf {
    UrbColors(
        bg = Color(0xFF101310), surface = Color(0xFF1A1E1A), surface2 = Color(0xFF232823),
        surface3 = Color(0xFF2D332C), line = Color(0xFF353C34), ink = Color(0xFFE6EAE3),
        ink2 = Color(0xFFB2BAB0), ink3 = Color(0xFF879085), primary = Color(0xFF8BD5B0),
        onPrimary = Color(0xFF00391F), primarySoft = Color(0xFF1D4C39), onPrimarySoft = Color(0xFFC4F0D8),
        danger = Color(0xFFFFB4AB), dangerSoft = Color(0xFF47231F), warn = Color(0xFFF5C56B),
        warnSoft = Color(0xFF45321A), info = Color(0xFFA9C7FF), infoSoft = Color(0xFF1F3149),
        dark = true, amoled = false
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
            bg = Color(0xFFF7F8F5), surface = Color.White, surface2 = Color(0xFFEFF2EC),
            surface3 = Color(0xFFE5E9E1), line = Color(0xFFDCE1D7), ink = Color(0xFF202420),
            ink2 = Color(0xFF555D54), ink3 = Color(0xFF7D857B),
            primary = primary, onPrimary = Color.White,
            primarySoft = primarySoft,
            onPrimarySoft = if (accent == Accent.GREEN) Color(0xFF0D3B29) else Color(0xFF202420),
            danger = Color(0xFFB3261E), dangerSoft = Color(0xFFFDECEA),
            warn = Color(0xFF8A5A00), warnSoft = Color(0xFFFFF6DC),
            info = Color(0xFF2A5EA8), infoSoft = Color(0xFFEAF3FF),
            dark = false, amoled = false
        )
    } else {
        UrbColors(
            bg = if (amoled) Color.Black else Color(0xFF101310),
            surface = if (amoled) Color(0xFF0B0D0B) else Color(0xFF1A1E1A),
            surface2 = if (amoled) Color(0xFF151815) else Color(0xFF232823),
            surface3 = if (amoled) Color(0xFF202420) else Color(0xFF2D332C),
            line = if (amoled) Color(0xFF2C312C) else Color(0xFF353C34),
            ink = Color(0xFFE6EAE3), ink2 = Color(0xFFB2BAB0), ink3 = Color(0xFF879085),
            primary = primary, onPrimary = Color(0xFF00391F),
            primarySoft = primarySoft, onPrimarySoft = Color(0xFFC4F0D8),
            danger = Color(0xFFFFB4AB), dangerSoft = Color(0xFF47231F),
            warn = Color(0xFFF5C56B), warnSoft = Color(0xFF45321A),
            info = Color(0xFFA9C7FF), infoSoft = Color(0xFF1F3149),
            dark = true, amoled = amoled
        )
    }
}

private val UrbShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp)
)

private val UrbType = Typography(
    displayLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 34.sp),
    headlineLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 26.sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 22.sp),
    titleLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 18.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 16.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 21.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
    labelMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 12.sp),
    labelSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 10.sp)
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
