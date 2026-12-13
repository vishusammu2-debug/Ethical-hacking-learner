package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val AurionDarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = Color.White,
    primaryContainer = ElectricBlueMuted,
    onPrimaryContainer = ElectricBlueBright,
    secondary = ElectricBlueBright,
    onSecondary = AurionBlack,
    secondaryContainer = AurionElevatedSurface,
    onSecondaryContainer = MetallicSilver,
    tertiary = CyberEmerald,
    onTertiary = AurionBlack,
    background = AurionBlack,
    onBackground = MetallicSilver,
    surface = AurionDeepSurface,
    onSurface = MetallicSilver,
    surfaceVariant = AurionCardSurface,
    onSurfaceVariant = MetallicSilverDim,
    outline = MetallicBorder,
    outlineVariant = Color(0xFF1B2638),
    error = CyberCrimson,
    onError = Color.White
)

private val AurionLightColorScheme = lightColorScheme(
    primary = ElectricBlueMuted,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6EAFF),
    onPrimaryContainer = Color(0xFF002B5C),
    secondary = ElectricBlue,
    onSecondary = Color.White,
    secondaryContainer = LightSurfaceVariant,
    onSecondaryContainer = LightOnBackground,
    tertiary = CyberEmerald,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnBackground,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE2E8F0),
    error = CyberCrimson,
    onError = Color.White
)

val AurionShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AurionTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) AurionDarkColorScheme else AurionLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AurionTypography,
        shapes = AurionShapes,
        content = content
    )
}
