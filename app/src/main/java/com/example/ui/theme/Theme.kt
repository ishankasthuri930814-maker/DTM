package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = BrightTeal,
    onPrimary = MidnightNavy,
    primaryContainer = DarkTealContainer,
    onPrimaryContainer = SoftTealContainer,
    secondary = PlateGold,
    onSecondary = MidnightNavy,
    secondaryContainer = PlateGoldDark,
    onSecondaryContainer = PlateGoldLight,
    tertiary = StatusVerifiedGreen,
    onTertiary = MidnightNavy,
    background = ObsidianBg,
    onBackground = ObsidianTextPrimary,
    surface = ObsidianSurface,
    onSurface = ObsidianTextPrimary,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = ObsidianTextSecondary,
    outline = ObsidianBorder,
    error = StatusErrorRed,
    errorContainer = StatusErrorBgDark,
    onErrorContainer = StatusErrorBgLight
)

private val ColorSurfaceVariantLight = androidx.compose.ui.graphics.Color(0xFFEAF0F8)

private val LightColorScheme = lightColorScheme(
    primary = EmeraldTeal,
    onPrimary = PureWhite,
    primaryContainer = SoftTealContainer,
    onPrimaryContainer = DarkTealContainer,
    secondary = PlateGold,
    onSecondary = MidnightNavy,
    secondaryContainer = PlateGoldLight,
    onSecondaryContainer = PlateGoldDark,
    tertiary = StatusVerifiedGreen,
    onTertiary = PureWhite,
    background = PorcelainBg,
    onBackground = SlateTextPrimary,
    surface = PureWhite,
    onSurface = SlateTextPrimary,
    surfaceVariant = ColorSurfaceVariantLight,
    onSurfaceVariant = SlateTextSecondary,
    outline = SlateBorder,
    error = StatusErrorRed,
    errorContainer = StatusErrorBgLight,
    onErrorContainer = StatusErrorBgDark
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun LankaAutoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
