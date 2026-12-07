package com.nutricontrol.app.ui

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary = Green40,
    onPrimary = Surface,
    primaryContainer = Green90,
    onPrimaryContainer = Green10,
    secondary = Teal40,
    onSecondary = Surface,
    secondaryContainer = Green90,
    onSecondaryContainer = Green10,
    tertiary = Blue40,
    onTertiary = Surface,
    tertiaryContainer = Blue90,
    onTertiaryContainer = Green10,
    background = SurfaceVariant,
    onBackground = Green10,
    surface = Surface,
    onSurface = Green10,
    surfaceVariant = SurfaceVariant,
    onSurfaceVariant = Green10,
    error = RedError,
    onError = Surface,
    errorContainer = RedErrorLight,
    onErrorContainer = RedError,
    outline = Green40.copy(alpha = 0.5f),
    outlineVariant = Green40.copy(alpha = 0.2f)
)

private val DarkColorScheme = darkColorScheme(
    primary = Green80,
    onPrimary = Green10,
    primaryContainer = Green40,
    onPrimaryContainer = Green90,
    secondary = Teal80,
    onSecondary = Green10,
    secondaryContainer = Green40,
    onSecondaryContainer = Green90,
    tertiary = Blue80,
    onTertiary = Green10,
    tertiaryContainer = Blue40,
    onTertiaryContainer = Blue90,
    background = SurfaceDark,
    onBackground = Green80,
    surface = SurfaceDark,
    onSurface = Green80,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = Green80,
    error = RedErrorDark,
    onError = Green10,
    errorContainer = RedError,
    onErrorContainer = RedErrorLight,
    outline = Green80.copy(alpha = 0.5f),
    outlineVariant = Green80.copy(alpha = 0.2f)
)

@Composable
fun NutriControlTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = NutriTypography,
        content = content
    )
}
