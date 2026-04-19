package com.emergent.stryker.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp

val AccentGreen = Color(0xFF3DDC84)
val AccentRed = Color(0xFFFF5C5C)
val BgRoot = Color(0xFF0B0F14)
val BgSurface = Color(0xFF111820)
val BgSurfaceAlt = Color(0xFF19222C)
val TextPrimary = Color(0xFFE6F0F5)
val TextMuted = Color(0xFF8FA1AD)

private val StrykerDark = darkColorScheme(
    primary = AccentGreen,
    onPrimary = Color.Black,
    secondary = AccentGreen,
    background = BgRoot,
    onBackground = TextPrimary,
    surface = BgSurface,
    onSurface = TextPrimary,
    surfaceVariant = BgSurfaceAlt,
    onSurfaceVariant = TextMuted,
    error = AccentRed,
)

private val StrykerLight = lightColorScheme(
    primary = AccentGreen,
    background = Color(0xFFF6F8FA),
    surface = Color.White,
)

private val StrykerTypography = Typography(
    titleLarge = TextStyle(fontSize = 22.sp),
    titleMedium = TextStyle(fontSize = 18.sp),
    bodyLarge = TextStyle(fontSize = 15.sp),
    bodyMedium = TextStyle(fontSize = 14.sp),
    bodySmall = TextStyle(fontSize = 12.sp),
    labelSmall = TextStyle(fontSize = 11.sp),
)

@Composable
fun StrykerTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme() || true // always dark by product decision
    MaterialTheme(
        colorScheme = if (dark) StrykerDark else StrykerLight,
        typography = StrykerTypography,
        content = content,
    )
}
