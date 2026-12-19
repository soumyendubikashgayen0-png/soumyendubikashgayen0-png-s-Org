package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val RoboVanceLightColorScheme = lightColorScheme(
    primary = RoyalBlue,
    onPrimary = PureWhite,
    primaryContainer = SurfaceTintSoft,
    onPrimaryContainer = DeepBlue,
    secondary = RoboticsGreen,
    onSecondary = PureWhite,
    secondaryContainer = SurfaceGreenSoft,
    onSecondaryContainer = DarkGreen,
    tertiary = DeepBlue,
    onTertiary = PureWhite,
    tertiaryContainer = LightBlueBg,
    onTertiaryContainer = DeepBlue,
    background = LightBlueBg,
    onBackground = InkPrimary,
    surface = PureWhite,
    onSurface = InkPrimary,
    surfaceVariant = SurfaceSlate,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = ColorCompat.SurfaceLow,
    surfaceContainer = LightBlueBg,
    surfaceContainerHigh = SurfaceTintSoft,
    surfaceContainerHighest = SurfaceCardBorder,
    outline = SurfaceCardBorder,
    outlineVariant = ColorCompat.OutlineSoft,
    error = StatusDanger,
    onError = PureWhite,
    errorContainer = SurfaceDangerSoft,
    onErrorContainer = StatusDanger,
)

private val RoboVanceDarkColorScheme = darkColorScheme(
    primary = RoyalBlueLight,
    onPrimary = DeepBlue,
    primaryContainer = DeepBlue,
    onPrimaryContainer = LightBlueBg,
    secondary = RoboticsGreenLight,
    onSecondary = DarkGreen,
    secondaryContainer = DarkGreen,
    onSecondaryContainer = SurfaceGreenSoft,
    tertiary = RoboticsGreen,
    onTertiary = PureWhite,
    background = DarkSurface,
    onBackground = PureWhite,
    surface = DarkSurfaceContainer,
    onSurface = PureWhite,
    surfaceVariant = DarkSurfaceHigh,
    onSurfaceVariant = ColorCompat.DarkMuted,
    outline = DarkBorder,
    outlineVariant = DarkSurfaceHigh,
    error = ColorCompat.ErrorLight,
    onError = DarkSurface,
    errorContainer = ColorCompat.ErrorDarkContainer,
    onErrorContainer = SurfaceDangerSoft,
)

private object ColorCompat {
    val SurfaceLow = androidx.compose.ui.graphics.Color(0xFFF6F9FE)
    val OutlineSoft = androidx.compose.ui.graphics.Color(0xFFE7EEF8)
    val DarkMuted = androidx.compose.ui.graphics.Color(0xFFA9BCD6)
    val ErrorLight = androidx.compose.ui.graphics.Color(0xFFFF8A8A)
    val ErrorDarkContainer = androidx.compose.ui.graphics.Color(0xFF5A1D20)
}

val RoboVanceShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun RoboVanceTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    // Default to the crisp official corporate white/light-blue & green identity
    val colorScheme = if (darkTheme) RoboVanceDarkColorScheme else RoboVanceLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = RoboVanceTypography,
        shapes = RoboVanceShapes,
        content = content,
    )
}
