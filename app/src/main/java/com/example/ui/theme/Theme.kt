package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DarkLiquidGlassColorScheme = darkColorScheme(
    primary = CyanAccent,
    secondary = TealAccent,
    tertiary = KeyTealText,
    background = DarkCanvasStart,
    surface = GlassBaseDark,
    surfaceVariant = KeyNumBg,
    onPrimary = DarkCanvasStart,
    onSecondary = DarkCanvasStart,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    onSurfaceVariant = TextSecondary,
    outline = GlassBorder
)

val AppShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DarkLiquidGlassColorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}
