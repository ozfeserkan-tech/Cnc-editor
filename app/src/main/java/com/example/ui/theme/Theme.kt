package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CadDarkScheme = darkColorScheme(
    primary = CadCyan,
    onPrimary = CadVoid,
    primaryContainer = CadSurface,
    onPrimaryContainer = CadTextPrimary,
    secondary = CadEmerald,
    onSecondary = CadVoid,
    tertiary = RapidAmber,
    onTertiary = CadVoid,
    background = CadVoid,
    onBackground = CadTextPrimary,
    surface = CadPanel,
    onSurface = CadTextPrimary,
    surfaceVariant = CadSurface,
    onSurfaceVariant = CadTextSecondary,
    outline = CadBorder,
    error = CadError,
    onError = CadTextPrimary,
)

val CadShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
)

@Composable
fun CncSimProTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = CadDarkScheme,
        typography = CadTypography,
        shapes = CadShapes,
        content = content,
    )
}
