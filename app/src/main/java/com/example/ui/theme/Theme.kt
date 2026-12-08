package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

val LocalGlassPalette = staticCompositionLocalOf { GlassThemePreset.CYAN_DARK }

val AppShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun MyApplicationTheme(
    themePreset: GlassThemePreset = GlassThemePreset.CYAN_DARK,
    content: @Composable () -> Unit
) {
    val scheme = darkColorScheme(
        primary = themePreset.primaryAccent,
        secondary = themePreset.secondaryAccent,
        tertiary = KeyTealText,
        background = themePreset.canvasStart,
        surface = themePreset.cardDark,
        surfaceVariant = themePreset.keyBg,
        onPrimary = themePreset.canvasStart,
        onSecondary = themePreset.canvasStart,
        onBackground = TextPrimary,
        onSurface = TextPrimary,
        onSurfaceVariant = TextSecondary,
        outline = GlassBorder
    )
    CompositionLocalProvider(LocalGlassPalette provides themePreset) {
        MaterialTheme(
            colorScheme = scheme,
            typography = Typography,
            shapes = AppShapes,
            content = content
        )
    }
}
