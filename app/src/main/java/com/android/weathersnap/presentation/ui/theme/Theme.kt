package com.android.weathersnap.presentation.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary          = AccentGreen,
    onPrimary        = Color.Black,
    secondary        = AccentBlue,
    background       = AppBackground,
    surface          = Surface,
    onBackground     = TextPrimary,
    onSurface        = TextPrimary,
    outline          = DividerColor,
    error            = ErrorText,
)

@Composable
fun WeatherSnapTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography  = WeatherSnapTypography,
        content     = content,
    )
}
