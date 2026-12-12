package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val WaveLightColorScheme = lightColorScheme(
    primary = DeepOceanBlue,
    onPrimary = Color.White,
    primaryContainer = DeepOceanBlueContainer,
    onPrimaryContainer = OnDeepOceanContainer,
    secondary = OceanTeal,
    onSecondary = Color.White,
    secondaryContainer = OceanTealContainer,
    onSecondaryContainer = OnOceanTealContainer,
    tertiary = WaveCyan,
    onTertiary = OnWaveCyanContainer,
    tertiaryContainer = WaveCyanContainer,
    onTertiaryContainer = OnWaveCyanContainer,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = LightOutline,
    error = WaveError,
    onError = Color.White
)

private val WaveDarkColorScheme = darkColorScheme(
    primary = WaveCyan,
    onPrimary = OnWaveCyanContainer,
    primaryContainer = DeepOceanBlue,
    onPrimaryContainer = Color(0xFFD6ECFF),
    secondary = OceanTeal,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF004F4F),
    onSecondaryContainer = Color(0xFFB3F2F0),
    tertiary = WaveCyan,
    onTertiary = OnWaveCyanContainer,
    tertiaryContainer = Color(0xFF0B4B5C),
    onTertiaryContainer = Color(0xFFC5F3FF),
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkOutline,
    error = WaveErrorDark,
    onError = Color(0xFF3F0606)
)

val WaveShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun WavePhotoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) WaveDarkColorScheme else WaveLightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = WaveTypography,
        shapes = WaveShapes,
        content = content
    )
}
