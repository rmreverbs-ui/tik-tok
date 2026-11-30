package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val MathraDarkColorScheme = darkColorScheme(
    primary = TukTukCrimson,
    onPrimary = Color.White,
    primaryContainer = TukTukCrimsonDark,
    onPrimaryContainer = Color.White,
    secondary = CeylonSaffron,
    onSecondary = NightAsphalt,
    secondaryContainer = Color(0xFF47300A),
    onSecondaryContainer = CeylonGoldLight,
    tertiary = GalleOceanTeal,
    onTertiary = Color.White,
    background = NightAsphalt,
    onBackground = WarmSand,
    surface = DeepSlate,
    onSurface = WarmSand,
    surfaceVariant = CardSurface,
    onSurfaceVariant = SoftAsh,
    outline = Color(0xFF334155),
    error = SignalRed,
    onError = Color.White
)

private val MathraLightColorScheme = lightColorScheme(
    primary = TukTukCrimson,
    onPrimary = Color.White,
    secondary = CeylonSaffron,
    onSecondary = NightAsphalt,
    tertiary = GalleOceanTeal,
    background = WarmSand,
    onBackground = NightAsphalt,
    surface = Color.White,
    onSurface = NightAsphalt
)

@Composable
fun MathraTukTukTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) MathraDarkColorScheme else MathraLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
