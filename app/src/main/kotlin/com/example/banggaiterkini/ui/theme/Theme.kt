package com.example.banggaiterkini.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = EditorialCrimsonDark,
    onPrimary = Color(0xFF1A0000),
    primaryContainer = EditorialCrimsonContainerDark,
    onPrimaryContainer = Color(0xFFFFDADA),
    secondary = EditorialMutedDark,
    background = EditorialPaperDark,
    onBackground = EditorialInkDark,
    surface = EditorialSurfaceDark,
    onSurface = EditorialInkDark,
    surfaceVariant = EditorialSurfaceVariantDark,
    onSurfaceVariant = EditorialMutedDark,
    outlineVariant = EditorialHairlineDark,
)

private val LightColorScheme = lightColorScheme(
    primary = EditorialCrimsonLight,
    onPrimary = Color.White,
    primaryContainer = EditorialCrimsonContainerLight,
    onPrimaryContainer = EditorialCrimsonLight,
    secondary = EditorialMutedLight,
    background = EditorialPaperLight,
    onBackground = EditorialInkLight,
    surface = EditorialSurfaceLight,
    onSurface = EditorialInkLight,
    surfaceVariant = EditorialSurfaceVariantLight,
    onSurfaceVariant = EditorialMutedLight,
    outlineVariant = EditorialHairlineLight,
)

@Composable
fun BanggaiterkiniTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        content = content,
    )
}
