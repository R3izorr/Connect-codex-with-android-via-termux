package com.example.crc.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = CrcNeutral,
    onPrimary = CrcPrimary,
    secondary = CrcSurfaceAlt,
    onSecondary = CrcPrimary,
    tertiary = CrcTertiary,
    onTertiary = CrcNeutral,
    background = CrcPrimary,
    onBackground = CrcNeutral,
    surface = CrcTerminalChrome,
    onSurface = CrcNeutral,
    surfaceVariant = CrcSecondary,
    onSurfaceVariant = CrcSurfaceAlt,
    outline = CrcSecondary,
    error = CrcError,
    onError = Color.White,
)

private val LightColorScheme = lightColorScheme(
    primary = CrcPrimary,
    onPrimary = CrcNeutral,
    secondary = CrcSecondary,
    onSecondary = CrcNeutral,
    tertiary = CrcTertiary,
    onTertiary = CrcNeutral,
    background = CrcNeutral,
    onBackground = CrcPrimary,
    surface = CrcSurface,
    onSurface = CrcPrimary,
    surfaceVariant = CrcSurfaceAlt,
    onSurfaceVariant = CrcSecondary,
    outline = CrcSurfaceAlt,
    error = CrcError,
    onError = Color.White,
)

@Composable
fun CRCTheme(
    darkTheme: Boolean = false,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        darkTheme -> DarkColorScheme
        dynamicColor && isSystemInDarkTheme() -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
