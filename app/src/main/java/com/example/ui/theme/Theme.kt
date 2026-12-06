package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ui.CncColorTheme

private val IndustrialCyanScheme = darkColorScheme(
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

private val AmberNightScheme = darkColorScheme(
    primary = RapidAmber,
    onPrimary = Color(0xFF090B0E),
    primaryContainer = Color(0xFF1B1F24),
    onPrimaryContainer = Color(0xFFF8FAFC),
    secondary = CadCyan,
    onSecondary = Color(0xFF090B0E),
    tertiary = ArcCwTeal,
    onTertiary = Color(0xFF090B0E),
    background = Color(0xFF090B0E),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF111418),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF1D2229),
    onSurfaceVariant = Color(0xFFA1A1AA),
    outline = Color(0xFF2E3440),
    error = CadError,
    onError = Color.White,
)

private val EmeraldProScheme = darkColorScheme(
    primary = CadEmerald,
    onPrimary = Color(0xFF061311),
    primaryContainer = Color(0xFF112622),
    onPrimaryContainer = Color(0xFFECFDF5),
    secondary = CadCyan,
    onSecondary = Color(0xFF061311),
    tertiary = RapidAmber,
    onTertiary = Color(0xFF061311),
    background = Color(0xFF061210),
    onBackground = Color(0xFFECFDF5),
    surface = Color(0xFF0C1C19),
    onSurface = Color(0xFFECFDF5),
    surfaceVariant = Color(0xFF142A26),
    onSurfaceVariant = Color(0xFF94B8B0),
    outline = Color(0xFF23423B),
    error = CadError,
    onError = Color.White,
)

private val CimcoClassicShellScheme = darkColorScheme(
    primary = Color(0xFF38BDF8),
    onPrimary = Color(0xFF0F172A),
    primaryContainer = Color(0xFF1E293B),
    onPrimaryContainer = Color(0xFFF1F5F9),
    secondary = CadEmerald,
    onSecondary = Color(0xFF0F172A),
    tertiary = RapidAmber,
    onTertiary = Color(0xFF0F172A),
    background = Color(0xFF0F172A),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF1E293B),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF273449),
    onSurfaceVariant = Color(0xFFCBD5E1),
    outline = Color(0xFF334155),
    error = CadError,
    onError = Color.White,
)

val CadShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
)

@Composable
fun CncSimProTheme(
    colorTheme: CncColorTheme = CncColorTheme.INDUSTRIAL_CYAN,
    content: @Composable () -> Unit,
) {
    val scheme = when (colorTheme) {
        CncColorTheme.INDUSTRIAL_CYAN -> IndustrialCyanScheme
        CncColorTheme.CIMCO_CLASSIC -> CimcoClassicShellScheme
        CncColorTheme.AMBER_NIGHT -> AmberNightScheme
        CncColorTheme.EMERALD_PRO -> EmeraldProScheme
    }
    MaterialTheme(
        colorScheme = scheme,
        typography = CadTypography,
        shapes = CadShapes,
        content = content,
    )
}
