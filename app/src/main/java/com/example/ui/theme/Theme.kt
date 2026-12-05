package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val BloxDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = DeepSpace,
    primaryContainer = CyberSurfaceElevated,
    onPrimaryContainer = TextPrimary,
    secondary = ArcadeGold,
    onSecondary = DeepSpace,
    secondaryContainer = ColorTokens.GoldContainer,
    onSecondaryContainer = ArcadeGold,
    tertiary = NeonMagenta,
    onTertiary = TextPrimary,
    background = DeepSpace,
    onBackground = TextPrimary,
    surface = CyberIndigo,
    onSurface = TextPrimary,
    surfaceVariant = CyberSurface,
    onSurfaceVariant = TextSecondary,
    outline = OutlineGlow,
    error = CrimsonAlert,
    onError = TextPrimary
)

private object ColorTokens {
    val GoldContainer = androidx.compose.ui.graphics.Color(0xFF3A2C08)
}

val BloxShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun BloxSurfersTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = BloxDarkColorScheme,
        typography = Typography,
        shapes = BloxShapes,
        content = content
    )
}
