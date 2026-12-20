package com.badru827i.networkanalysis.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.badru827i.networkanalysis.data.model.ThemeMode

@Immutable
data class GlassPalette(
    val isDark: Boolean,
    val bgTop: Color,
    val bgBottom: Color,
    val glassFillTop: Color,
    val glassFillBottom: Color,
    val glassBorderStart: Color,
    val glassBorderEnd: Color,
    val navBarFill: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val divider: Color,
    val glowPrimary: Color,
    val glowSecondary: Color,
    val glowTertiary: Color
)

private val DarkGlassPalette = GlassPalette(
    isDark = true,
    bgTop = MidnightBgTop,
    bgBottom = MidnightBgBottom,
    glassFillTop = Color(0xA616214A),
    glassFillBottom = Color(0x880D1432),
    glassBorderStart = Color(0x7038BDF8),
    glassBorderEnd = Color(0x558B5CF6),
    navBarFill = Color(0xD90B122B),
    textPrimary = DarkTextPrimary,
    textSecondary = DarkTextSecondary,
    divider = Color(0x286366F1),
    glowPrimary = Color(0x3D6366F1),
    glowSecondary = Color(0x3038BDF8),
    glowTertiary = Color(0x32A855F7)
)

private val LightGlassPalette = GlassPalette(
    isDark = false,
    bgTop = FrostBgTop,
    bgBottom = FrostBgBottom,
    glassFillTop = Color(0xEBFFFFFF),
    glassFillBottom = Color(0xC7EEF3FF),
    glassBorderStart = Color(0x666366F1),
    glassBorderEnd = Color(0x50A855F7),
    navBarFill = Color(0xEBF5F8FF),
    textPrimary = LightTextPrimary,
    textSecondary = LightTextSecondary,
    divider = Color(0x224F46E5),
    glowPrimary = Color(0x246366F1),
    glowSecondary = Color(0x2038BDF8),
    glowTertiary = Color(0x20A855F7)
)

val LocalGlassPalette = staticCompositionLocalOf { DarkGlassPalette }

private val DarkColors = darkColorScheme(
    primary = Indigo400,
    onPrimary = Color.White,
    secondary = ElectricBlue,
    onSecondary = MidnightBgTop,
    tertiary = PurpleNeon,
    background = MidnightBgTop,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = Color(0xFF1A244A),
    onSurfaceVariant = DarkTextSecondary,
    error = RoseDanger,
    onError = Color.White
)

private val LightColors = lightColorScheme(
    primary = Indigo600,
    onPrimary = Color.White,
    secondary = Blue600,
    onSecondary = Color.White,
    tertiary = Purple500,
    background = FrostBgTop,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = Color(0xFFE5ECFF),
    onSurfaceVariant = LightTextSecondary,
    error = RoseDanger,
    onError = Color.White
)

@Composable
fun NetworkAnalysisTheme(
    themeMode: ThemeMode,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    val glassPalette = if (darkTheme) DarkGlassPalette else LightGlassPalette
    val colorScheme = if (darkTheme) DarkColors else LightColors

    CompositionLocalProvider(LocalGlassPalette provides glassPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NetworkTypography,
            content = content
        )
    }
}
