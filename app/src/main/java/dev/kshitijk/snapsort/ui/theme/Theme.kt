package dev.kshitijk.snapsort.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.Composable

enum class Appearance { System, Light, Dark }

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkSurface,
    background = DarkSurface,
    onBackground = DarkOnSurface,
    surfaceContainerLow = Color(0xFF242426),
    outline = Color(0xFF3A3A3C),
    primaryContainer = Color(0xFFF5B7B8),
    onPrimaryContainer = Color(0xFF1C1C1E),
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceContainer = DarkContainer,
    secondary = DarkSecondary
)

private val LightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightSurface,
    background = LightSurface,
    onBackground = LightOnSurface,
    surfaceContainerLow = Color(0xFFF2F2F7),
    outline = Color(0xFFD1D1D6),
    primaryContainer = Color(0xFFFFD9DD),
    onPrimaryContainer = Color(0xFF40000D),
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceContainer = LightContainer,
    secondary = LightSecondary
)

@Composable
fun SnapSortTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
