package com.motorcycletracker.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = BrandPrimary,
    onPrimary = OnBrandPrimary,
    primaryContainer = BrandPrimaryContainer,
    onPrimaryContainer = OnBrandPrimaryContainer,
    secondary = BrandAccent,
    onSecondary = OnBrandAccent,
    secondaryContainer = BrandAccentContainer,
    onSecondaryContainer = OnBrandAccentContainer,
    tertiary = BrandAccentText,
    onTertiary = OnBrandPrimary,
    tertiaryContainer = BrandAccentContainer,
    onTertiaryContainer = OnBrandAccentContainer,
    background = AppBackground,
    onBackground = AppOnSurface,
    surface = AppSurface,
    onSurface = AppOnSurface,
    surfaceTint = Color.Transparent,
    surfaceContainerLowest = AppSurface,
    surfaceContainerLow = AppSurface,
    surfaceContainer = AppSurface,
    surfaceContainerHigh = AppSurface,
    surfaceContainerHighest = AppSurface,
    surfaceVariant = AppSurfaceVariant,
    onSurfaceVariant = AppOnSurfaceVariant,
    outline = AppOutline,
    outlineVariant = AppOutline
)

@Composable
fun MotorcycleMaintenanceTrackerTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LightColors,
        typography = AppTypography,
        content = content
    )
}
