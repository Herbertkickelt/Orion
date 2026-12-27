package com.stellarorion.strategy.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object OrionColors {
    val SpaceBlack = Color(0xFF030712)
    val PanelSlate = Color(0xFF0B0F19)
    val SurfaceElevated = Color(0xFF111827)
    val BorderSubtle = Color(0xFF1F2937)
    val LaserCyan = Color(0xFF06B6D4)
    val AmberGold = Color(0xFFF59E0B)
    val EmeraldSuccess = Color(0xFF10B981)
    val CrimsonDanger = Color(0xFFEF4444)
    val IndigoAccent = Color(0xFF818CF8)
    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFF94A3B8)
}

val MonoNumericStyle = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontFeatureSettings = "tnum",
    fontWeight = FontWeight.SemiBold
)

private val OrionDarkColorScheme = darkColorScheme(
    primary = OrionColors.LaserCyan,
    onPrimary = Color(0xFF021017),
    secondary = OrionColors.AmberGold,
    onSecondary = Color(0xFF1C1102),
    tertiary = OrionColors.EmeraldSuccess,
    background = OrionColors.SpaceBlack,
    onBackground = OrionColors.TextPrimary,
    surface = OrionColors.PanelSlate,
    onSurface = OrionColors.TextPrimary,
    surfaceVariant = OrionColors.SurfaceElevated,
    onSurfaceVariant = OrionColors.TextSecondary,
    outline = OrionColors.BorderSubtle,
    error = OrionColors.CrimsonDanger,
    onError = Color.White
)

private val OrionTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        letterSpacing = 0.5.sp,
        color = OrionColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        letterSpacing = 0.3.sp,
        color = OrionColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = OrionColors.TextPrimary
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        letterSpacing = 0.4.sp,
        color = OrionColors.TextSecondary
    )
)

@Composable
fun StellarOrionTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = OrionDarkColorScheme,
        typography = OrionTypography,
        content = content
    )
}
