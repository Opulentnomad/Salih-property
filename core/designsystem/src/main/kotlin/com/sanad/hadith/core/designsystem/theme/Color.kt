package com.sanad.hadith.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import com.sanad.hadith.core.designsystem.theme.SanadPalette as P

/** Material 3 colour roles mapped onto the SANAD palette (light mode). */
val SanadLightColorScheme: ColorScheme = lightColorScheme(
    primary = P.ForestGreen,
    onPrimary = P.WarmIvory,
    primaryContainer = P.DeepGreen,
    onPrimaryContainer = P.WarmIvory,
    secondary = P.DeepGreen,
    onSecondary = P.WarmIvory,
    secondaryContainer = P.DeepGreen,
    onSecondaryContainer = P.WarmIvory,
    tertiary = P.GoldOnLight,
    onTertiary = P.WarmIvory,
    tertiaryContainer = P.AntiqueGold,
    onTertiaryContainer = P.Charcoal,
    background = P.WarmIvory,
    onBackground = P.Charcoal,
    surface = P.WarmIvory,
    onSurface = P.Charcoal,
    surfaceVariant = P.LightSurface,
    onSurfaceVariant = P.DeepGreen,
    surfaceContainerLowest = P.LightSurface,
    surfaceContainerLow = P.LightSurface,
    surfaceContainer = P.LightSurface,
    surfaceContainerHigh = P.LightSurface,
    surfaceContainerHighest = P.LightSurface,
    surfaceBright = P.LightSurface,
    outline = P.Outline,
    outlineVariant = P.Outline.copy(alpha = 0.30f),
    inverseSurface = P.Charcoal,
    inverseOnSurface = P.WarmIvory,
    inversePrimary = P.AntiqueGold,
    surfaceTint = P.ForestGreen,
)

/** Material 3 colour roles mapped onto the SANAD palette (dark mode). */
val SanadDarkColorScheme: ColorScheme = darkColorScheme(
    primary = P.WarmIvory,
    onPrimary = P.ForestGreen,
    primaryContainer = P.DeepGreen,
    onPrimaryContainer = P.WarmIvory,
    secondary = P.AntiqueGold,
    onSecondary = P.Charcoal,
    secondaryContainer = P.DeepGreen,
    onSecondaryContainer = P.WarmIvory,
    tertiary = P.AntiqueGold,
    onTertiary = P.Charcoal,
    tertiaryContainer = P.DeepGreen,
    onTertiaryContainer = P.AntiqueGold,
    background = P.DarkBackground,
    onBackground = P.WarmIvory,
    surface = P.DarkBackground,
    onSurface = P.WarmIvory,
    surfaceVariant = P.Charcoal,
    onSurfaceVariant = P.WarmIvory,
    surfaceContainerLowest = P.DarkBackground,
    surfaceContainerLow = P.Charcoal,
    surfaceContainer = P.DarkSurfaceGreen,
    surfaceContainerHigh = P.Charcoal,
    surfaceContainerHighest = P.Charcoal,
    surfaceBright = P.Charcoal,
    outline = P.Outline,
    outlineVariant = P.Outline.copy(alpha = 0.45f),
    inverseSurface = P.WarmIvory,
    inverseOnSurface = P.Charcoal,
    inversePrimary = P.ForestGreen,
    surfaceTint = P.DeepGreen,
)
