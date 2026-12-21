package com.zhouyongxin.xagnthub.core.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Apple-style minimal palette: black / white / grey only.
val Ink = Color(0xFF1D1D1F)
val InkSecondary = Color(0xFF6E6E73)
val Paper = Color(0xFFFAFAF8)
val CardWhite = Color(0xFFFFFFFF)
val Hairline = Color(0xFFE3E3E6)
val Silver = Color(0xFFC7C7CC)
val StatusGreen = Color(0xFF248A3D)
val StatusOrange = Color(0xFFB25000)

private val LightColors = lightColorScheme(
    primary = Ink,
    onPrimary = Color.White,
    secondary = InkSecondary,
    onSecondary = Color.White,
    background = Paper,
    onBackground = Ink,
    surface = CardWhite,
    onSurface = Ink,
    surfaceVariant = Color(0xFFF0EFEC),
    secondaryContainer = Ink,
    onSecondaryContainer = Color.White,
    primaryContainer = Color(0xFFE8E8ED),
    onPrimaryContainer = Ink,
    onSurfaceVariant = InkSecondary,
    outline = Hairline,
    error = Color(0xFFB3261E)
)

private val DarkColors = darkColorScheme(
    primary = Color.White,
    onPrimary = Ink,
    secondary = Silver,
    onSecondary = Ink,
    background = Color(0xFF121212),
    onBackground = Color(0xFFF5F5F7),
    surface = Color(0xFF1E1E1E),
    onSurface = Color(0xFFF5F5F7),
    surfaceVariant = Color(0xFF2C2C2E),
    secondaryContainer = Color.White,
    onSecondaryContainer = Ink,
    primaryContainer = Color(0xFF3A3A3C),
    onPrimaryContainer = Color.White,
    onSurfaceVariant = Color(0xFFAEAEB2),
    outline = Color(0xFF38383A),
    error = Color(0xFFFFB4AB)
)

private val AppTypography = Typography(
    headlineLarge = TextStyle(fontSize = 32.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 17.sp),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium)
)

@Composable
fun XAgntHubTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AppTypography,
        content = content
    )
}
