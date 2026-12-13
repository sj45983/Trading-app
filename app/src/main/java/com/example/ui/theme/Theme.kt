package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp

private fun buildSunnyQuantColorScheme(accent: TerminalAccentPreset) = darkColorScheme(
    primary = accent.primary,
    onPrimary = ObsidianVoid,
    primaryContainer = accent.container,
    onPrimaryContainer = accent.light,
    secondary = EmeraldBullish,
    onSecondary = ObsidianVoid,
    secondaryContainer = EmeraldDim,
    onSecondaryContainer = EmeraldBullish,
    tertiary = CyanLiquidity,
    onTertiary = ObsidianVoid,
    tertiaryContainer = CyanDim,
    onTertiaryContainer = CyanLiquidity,
    error = CrimsonBearish,
    onError = ObsidianVoid,
    errorContainer = CrimsonDim,
    onErrorContainer = CrimsonBearish,
    background = ObsidianVoid,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceElevated,
    surfaceContainerHigh = ObsidianSurfaceBright,
    outline = ObsidianBorder,
    outlineVariant = ObsidianBorder
)

val SunnyQuantShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SunnyQuantTheme(
    appearance: TerminalAppearanceConfig = TerminalAppearanceConfig(),
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalTerminalAppearance provides appearance) {
        MaterialTheme(
            colorScheme = buildSunnyQuantColorScheme(appearance.accentPreset),
            typography = Typography,
            shapes = SunnyQuantShapes,
            content = content
        )
    }
}
