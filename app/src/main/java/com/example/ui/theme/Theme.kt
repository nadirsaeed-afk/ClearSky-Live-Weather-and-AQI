package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val AtmosphereColorScheme = darkColorScheme(
    primary = SkyAzure,
    onPrimary = MidnightVoid,
    primaryContainer = Color(0xFF0C4A6E),
    onPrimaryContainer = Color(0xFFE0F2FE),
    secondary = SolarAmber,
    onSecondary = MidnightVoid,
    secondaryContainer = Color(0xFF451A03),
    onSecondaryContainer = SolarGlow,
    tertiary = LunarSilver,
    onTertiary = MidnightVoid,
    background = DeepNavy,
    onBackground = TextPrimary,
    surface = Color(0xFF0D162F),
    onSurface = TextPrimary,
    surfaceVariant = Color(0xFF172342),
    onSurfaceVariant = TextSecondary,
    outline = GlassCardBorder,
    outlineVariant = Color(0x1FFFFFFF),
    error = AqiUnhealthy,
    onError = Color.White,
)

val AtmosphereShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun AtmosphereTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AtmosphereColorScheme,
        typography = AtmosphereTypography,
        shapes = AtmosphereShapes,
        content = content,
    )
}
