package dev.kshitijk.snapsort.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.Composable

import androidx.compose.ui.text.font.*
import androidx.compose.material3.Typography
import dev.kshitijk.snapsort.R

private val display = FontFamily(Font(R.font.fraunces, FontWeight.Bold))
private val reading = FontFamily(Font(R.font.karla), Font(R.font.karla_bold, FontWeight.Bold))
private val type = Typography().run {
    copy(
        headlineLarge = headlineLarge.copy(fontFamily = display),
        headlineMedium = headlineMedium.copy(fontFamily = display),
        headlineSmall = headlineSmall.copy(fontFamily = display),
        titleLarge = titleLarge.copy(fontFamily = display),
        titleMedium = titleMedium.copy(fontFamily = reading, fontWeight = FontWeight.Bold),
        titleSmall = titleSmall.copy(fontFamily = reading),
        bodyLarge = bodyLarge.copy(fontFamily = reading),
        bodyMedium = bodyMedium.copy(fontFamily = reading),
        bodySmall = bodySmall.copy(fontFamily = reading),
        labelLarge = labelLarge.copy(fontFamily = reading, fontWeight = FontWeight.Bold),
        labelMedium = labelMedium.copy(fontFamily = reading),
        labelSmall = labelSmall.copy(fontFamily = reading)
    )
}

enum class Appearance { System, Light, Dark }

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    secondaryContainer = Color(0xFF66391D),
    onSecondaryContainer = Color(0xFFFFDFC7),
    surfaceContainerHigh = Color(0xFF23362E),
    surfaceContainerHighest = Color(0xFF2A4337),
    onPrimary = DarkSurface,
    background = DarkSurface,
    onBackground = DarkOnSurface,
    surfaceContainerLow = Color(0xFF1F302A),
    outline = Color(0xFF3A3A3C),
    primaryContainer = Color(0xFF244C3B),
    onPrimaryContainer = Color(0xFFCAEDD8),
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceContainer = DarkContainer,
    secondary = DarkSecondary
)

private val LightColorScheme = lightColorScheme(
    primary = LightPrimary,
    secondaryContainer = Color(0xFFFFDCBD),
    onSecondaryContainer = Color(0xFF6C2E10),
    surfaceContainerHigh = Color(0xFFF5F0E6),
    surfaceContainerHighest = Color(0xFFECE7DA),
    outlineVariant = Color(0xFFDAD6C6),
    onPrimary = LightSurface,
    background = LightSurface,
    onBackground = LightOnSurface,
    surfaceContainerLow = Color(0xFFFAF6EC),
    outline = Color(0xFF9A9D89),
    primaryContainer = Color(0xFFE1EBDD),
    onPrimaryContainer = Color(0xFF143B2F),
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
        colorScheme = colorScheme, typography = type,
        content = content
    )
}
