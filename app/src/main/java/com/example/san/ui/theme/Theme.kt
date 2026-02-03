package com.example.san.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = OrangeColor,
    onPrimary = WhiteColor,

    secondary = OrangeColor,
    onSecondary = WhiteColor,

    background = BlackColor,
    onBackground = WhiteColor,

    surface = GrayColor,
    onSurface = WhiteColor,

    tertiary = OrangeColor,
    onTertiary = WhiteColor
)

private val LightColorScheme = lightColorScheme(
    primary = OrangeColor,
    onPrimary = WhiteColor,

    secondary = OrangeColor,
    onSecondary = WhiteColor,

    background = WhiteColor,
    onBackground = BlackColor,

    surface = WhiteColor,
    onSurface = BlackColor,

    tertiary = OrangeColor,
    onTertiary = WhiteColor
)

@Composable
fun SANTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}