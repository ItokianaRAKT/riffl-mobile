package com.aucta.riffl.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Fixed brand palette: the paper/ink identity is the design, so no dynamic color or dark variant.
private val RifflColors = lightColorScheme(
    primary = Ink,
    onPrimary = Paper,
    secondary = Accent,
    onSecondary = Color.White,
    background = Paper,
    onBackground = Ink,
    surface = Paper,
    onSurface = Ink,
    onSurfaceVariant = InkSoft,
    surfaceContainerLow = Color.White,
    surfaceContainerHigh = Color(0xFFFBF8F2),
    outline = Hairline,
    outlineVariant = Hairline,
    error = AlertRed,
)

@Composable
fun RifflTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = RifflColors, typography = Typography, content = content)
}
