package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val ApexDarkColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = ObsidianBlack,
    primaryContainer = GlassNavyCard,
    onPrimaryContainer = NeonCyanSoft,
    secondary = NeonGreen,
    onSecondary = ObsidianBlack,
    secondaryContainer = DeepNavySurface,
    onSecondaryContainer = NeonGreenSoft,
    tertiary = NeonPurple,
    onTertiary = TextPrimary,
    tertiaryContainer = ElevatedNavyCard,
    onTertiaryContainer = TextPrimary,
    background = ObsidianBlack,
    onBackground = TextPrimary,
    surface = MidnightNavy,
    onSurface = TextPrimary,
    surfaceVariant = GlassNavyCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBlack,
    surfaceContainerLow = MidnightNavy,
    surfaceContainer = DeepNavySurface,
    surfaceContainerHigh = GlassNavyCard,
    surfaceContainerHighest = ElevatedNavyCard,
    outline = GlassBorder,
    outlineVariant = GlassBorderBright,
    error = ErrorCoral,
    onError = Color.White
)

val ApexShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ApexVaultTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ApexDarkColorScheme,
        typography = ApexTypography,
        shapes = ApexShapes,
        content = content
    )
}
