package com.example.karen.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val KarenDarkColorScheme = darkColorScheme(
    primary = KarenPrimary,
    onPrimary = KarenOnPrimary,
    primaryContainer = KarenPrimaryContainer,
    onPrimaryContainer = KarenOnPrimaryContainer,
    secondary = KarenSecondary,
    onSecondary = KarenOnSecondary,
    secondaryContainer = KarenSecondaryContainer,
    onSecondaryContainer = KarenOnSecondaryContainer,
    tertiary = KarenTertiary,
    onTertiary = KarenOnTertiary,
    background = KarenBackground,
    onBackground = KarenOnBackground,
    surface = KarenSurface,
    onSurface = KarenOnSurface,
    surfaceVariant = KarenSurfaceVariant,
    onSurfaceVariant = KarenOnSurfaceVariant
)

@Composable
fun KarenTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = KarenDarkColorScheme,
        typography = Typography,
        content = content
    )
}
