
package edu.virginia.cs4720.fdu5py.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColors = darkColorScheme(
    primary = AnchorCyan,
    onPrimary = AnchorBackground,
    primaryContainer = AnchorBlue,
    onPrimaryContainer = AnchorText,

    secondary = AnchorCyan,
    onSecondary = AnchorBackground,
    secondaryContainer = AnchorBlueLight,
    onSecondaryContainer = AnchorText,

    background = AnchorBackground,
    onBackground = AnchorText,

    surface = AnchorSurface,
    onSurface = AnchorText,
    surfaceVariant = AnchorSurfaceAlt,
    onSurfaceVariant = AnchorMuted,

    outline = AnchorOutline,
    outlineVariant = AnchorOutline,
    error = Color(0xFFFFA6A6)
)

private val LightColors = lightColorScheme(
    primary = AnchorLightBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6ECF2),
    onPrimaryContainer = AnchorLightText,

    secondary = AnchorLightCyan,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCEFF0),
    onSecondaryContainer = AnchorLightText,

    background = AnchorLightBackground,
    onBackground = AnchorLightText,

    surface = AnchorLightSurface,
    onSurface = AnchorLightText,
    surfaceVariant = AnchorLightSurfaceAlt,
    onSurfaceVariant = AnchorLightMuted,

    outline = AnchorLightOutline,
    outlineVariant = AnchorLightOutline,
    error = Color(0xFFB3261E)
)

@Composable
fun Anchorfdu5pyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = Typography,
        content = content
    )
}
