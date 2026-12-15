package com.motorcycletracker.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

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

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFFB68F),
    onPrimary = Color(0xFF4E1D00),
    primaryContainer = Color(0xFF71320F),
    onPrimaryContainer = Color(0xFFFFDCCB),
    secondary = Color(0xFFE5B9A5),
    onSecondary = Color(0xFF442A20),
    secondaryContainer = Color(0xFF5D3F34),
    onSecondaryContainer = Color(0xFFFFDBCC),
    tertiary = Color(0xFFD6C6FF),
    onTertiary = Color(0xFF34275A),
    tertiaryContainer = Color(0xFF4B3D73),
    onTertiaryContainer = Color(0xFFE9DDFF),
    background = Color(0xFF151310),
    onBackground = Color(0xFFE8E2DA),
    surface = Color(0xFF1C1A16),
    onSurface = Color(0xFFE8E2DA),
    surfaceTint = Color.Transparent,
    surfaceContainerLowest = Color(0xFF100F0C),
    surfaceContainerLow = Color(0xFF201E1A),
    surfaceContainer = Color(0xFF24221E),
    surfaceContainerHigh = Color(0xFF2E2C27),
    surfaceContainerHighest = Color(0xFF393731),
    surfaceVariant = Color(0xFF49453F),
    onSurfaceVariant = Color(0xFFD0C8BC),
    outline = AppOutlineDark,
    outlineVariant = AppOutlineDark
)

@Composable
fun MotorcycleMaintenanceTrackerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            (view.context as? Activity)?.window?.let { window ->
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AppTypography,
        content = content
    )
}
