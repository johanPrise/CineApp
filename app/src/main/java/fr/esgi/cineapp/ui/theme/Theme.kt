package fr.esgi.cineapp.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val CineDarkColorScheme = darkColorScheme(
    primary = CinePrimary,
    onPrimary = CineTextPrimary,
    primaryContainer = CineSurfaceVariant,
    onPrimaryContainer = CineTextPrimary,
    secondary = CinePrimary,
    onSecondary = CineTextPrimary,
    background = CineBackground,
    onBackground = CineTextPrimary,
    surface = CineSurface,
    onSurface = CineTextPrimary,
    surfaceVariant = CineSurfaceVariant,
    onSurfaceVariant = CineTextSecondary,
    error = CineError,
    onError = CineTextPrimary,
    tertiary = CineGold,
    onTertiary = Color(0xFF422D00)
)

private val CineLightColorScheme = lightColorScheme(
    primary = Color(0xFFC62828),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDAD9),
    onPrimaryContainer = Color(0xFF410002),
    secondary = Color(0xFFC62828),
    onSecondary = Color.White,
    background = Color(0xFFF3F3F7),
    onBackground = Color(0xFF1C1B1F),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1C1B1F),
    surfaceVariant = Color(0xFFE8E7EF),
    onSurfaceVariant = Color(0xFF49454F),
    error = Color(0xFFB3261E),
    onError = Color.White,
    tertiary = Color(0xFF795900),
    onTertiary = Color.White
)

@Composable
fun CineAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) CineDarkColorScheme else CineLightColorScheme,
        typography = Typography,
        content = content
    )
}
