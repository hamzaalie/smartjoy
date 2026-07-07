package com.smartjoy.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColors = lightColorScheme(
    primary = SmartJoyBlue,
    secondary = SmartJoyGreen,
    background = SmartJoyBackground,
    error = SmartJoyError
)

private val DarkColors = darkColorScheme(
    primary = SmartJoyBlue,
    secondary = SmartJoyGreen,
    error = SmartJoyError
)

@Composable
fun SmartJoyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colors,
        typography = MaterialTheme.typography,
        content = content
    )
}
