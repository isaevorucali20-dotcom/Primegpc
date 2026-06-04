package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DynamicLightColorScheme = lightColorScheme(
    primary = CyberCyan,
    secondary = ElectricPurple,
    tertiary = BioGreen,
    background = SpaceBlack,
    surface = SlateDark,
    onPrimary = Color.White,
    onSecondary = PureWhite,
    onBackground = PureWhite,
    onSurface = PureWhite,
    surfaceVariant = CardDark,
    outline = BoundaryGrey
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = false, // Shifted to standard light-based presentation
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    // Always use our hyper-crafted Vibrant Light palette theme
    MaterialTheme(
        colorScheme = DynamicLightColorScheme,
        typography = Typography,
        content = content
    )
}
