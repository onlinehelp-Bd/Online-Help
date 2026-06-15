package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val CustomColorScheme = lightColorScheme(
    primary = GeoPurpleAccent,
    onPrimary = androidx.compose.ui.graphics.Color.White,
    primaryContainer = GeoPurpleLight,
    onPrimaryContainer = GeoPurpleAccent,
    background = GeoBackground,
    onBackground = GeoTextPrimary,
    surface = GeoBackground,
    onSurface = GeoTextPrimary,
    surfaceVariant = GeoLilacBg,
    onSurfaceVariant = GeoTextSecondary,
    outline = GeoBorder
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = CustomColorScheme,
        typography = Typography,
        content = content
    )
}
