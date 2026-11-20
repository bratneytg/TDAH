package app.chispa.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF5B5BD6),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE6E6FF),
    onPrimaryContainer = Color(0xFF1C1B6E),
    secondary = Color(0xFF6B6B8A),
    tertiary = Color(0xFF9A5B00),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFEBC2),
    onTertiaryContainer = Color(0xFF4A2F00),
    background = Color(0xFFF8F7FF),
    onBackground = Color(0xFF1A1A24),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1A1A24),
    surfaceVariant = Color(0xFFEDECF7),
    onSurfaceVariant = Color(0xFF55556B),
    outlineVariant = Color(0xFFDAD9E8),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFA3A3FF),
    onPrimary = Color(0xFF14134F),
    primaryContainer = Color(0xFF2C2C80),
    onPrimaryContainer = Color(0xFFE6E6FF),
    secondary = Color(0xFFB4B4D0),
    tertiary = Color(0xFFFFC857),
    onTertiary = Color(0xFF3A2400),
    tertiaryContainer = Color(0xFF5A3C00),
    onTertiaryContainer = Color(0xFFFFEBC2),
    background = Color(0xFF121218),
    onBackground = Color(0xFFEDEDF7),
    surface = Color(0xFF1B1B24),
    onSurface = Color(0xFFEDEDF7),
    surfaceVariant = Color(0xFF2A2A36),
    onSurfaceVariant = Color(0xFFC4C4D6),
    outlineVariant = Color(0xFF3B3B4B),
)

@Composable
fun ChispaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content,
    )
}
