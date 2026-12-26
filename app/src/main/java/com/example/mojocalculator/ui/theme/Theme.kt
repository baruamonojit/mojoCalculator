package com.example.mojocalculator.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = CalcDarkPrimary,
    onPrimary = CalcDarkOnPrimary,
    primaryContainer = CalcDarkPrimaryContainer,
    onPrimaryContainer = CalcDarkOnPrimaryContainer,
    secondary = CalcDarkSecondary,
    onSecondary = CalcDarkOnSecondary,
    secondaryContainer = CalcDarkSecondaryContainer,
    onSecondaryContainer = CalcDarkOnSecondaryContainer,
    tertiary = CalcDarkTertiary,
    onTertiary = CalcDarkOnTertiary,
    tertiaryContainer = CalcDarkTertiaryContainer,
    onTertiaryContainer = CalcDarkOnTertiaryContainer,
    background = CalcDarkBackground,
    onBackground = CalcDarkOnBackground,
    surface = CalcDarkSurface,
    onSurface = CalcDarkOnSurface,
    onSurfaceVariant = CalcDarkOnSurfaceVariant,
    surfaceContainer = CalcDarkSurfaceContainer,
    surfaceContainerHigh = CalcDarkSurfaceContainerHigh,
    surfaceContainerHighest = CalcDarkSurfaceContainerHighest,
    error = CalcDarkError
)

private val LightColorScheme = lightColorScheme(
    primary = CalcLightPrimary,
    onPrimary = CalcLightOnPrimary,
    primaryContainer = CalcLightPrimaryContainer,
    onPrimaryContainer = CalcLightOnPrimaryContainer,
    secondary = CalcLightSecondary,
    onSecondary = CalcLightOnSecondary,
    secondaryContainer = CalcLightSecondaryContainer,
    onSecondaryContainer = CalcLightOnSecondaryContainer,
    tertiary = CalcLightTertiary,
    onTertiary = CalcLightOnTertiary,
    tertiaryContainer = CalcLightTertiaryContainer,
    onTertiaryContainer = CalcLightOnTertiaryContainer,
    background = CalcLightBackground,
    onBackground = CalcLightOnBackground,
    surface = CalcLightSurface,
    onSurface = CalcLightOnSurface,
    onSurfaceVariant = CalcLightOnSurfaceVariant,
    surfaceContainer = CalcLightSurfaceContainer,
    surfaceContainerHigh = CalcLightSurfaceContainerHigh,
    surfaceContainerHighest = CalcLightSurfaceContainerHighest,
    error = CalcLightError
)

@Composable
fun MojoCalculatorTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
