package com.ingilizce.mikro.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight

/** Brand gradient used by the flashcard (and the home-screen widget). */
val HeroGradient = Brush.linearGradient(listOf(Color(0xFF3B5BDB), Color(0xFF7048E8)))

private val LightColors = lightColorScheme(
    primary = Color(0xFF3B5BDB),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDFE5FF),
    onPrimaryContainer = Color(0xFF0B1B5E),
    secondary = Color(0xFF5B6178),
    secondaryContainer = Color(0xFFE3E5F1),
    onSecondaryContainer = Color(0xFF181C2C),
    tertiary = Color(0xFF7048E8),
    tertiaryContainer = Color(0xFFEDE5FF),
    onTertiaryContainer = Color(0xFF2A0E73),
    background = Color(0xFFF5F6FA),
    onBackground = Color(0xFF15171E),
    surface = Color(0xFFF5F6FA),
    onSurface = Color(0xFF15171E),
    surfaceVariant = Color(0xFFE4E6EF),
    onSurfaceVariant = Color(0xFF5A5E6E),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color(0xFFEFF1F7),
    surfaceContainerHigh = Color(0xFFE8EBF3),
    surfaceContainerHighest = Color(0xFFE1E4EE),
    outline = Color(0xFF8B90A2),
    outlineVariant = Color(0xFFE0E3EC),
    error = Color(0xFFD03A44),
    errorContainer = Color(0xFFFFE2E3),
    onErrorContainer = Color(0xFF5C0A12),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFB3C1FF),
    onPrimary = Color(0xFF0F2470),
    primaryContainer = Color(0xFF2A42A6),
    onPrimaryContainer = Color(0xFFDFE5FF),
    secondary = Color(0xFFC3C6D9),
    secondaryContainer = Color(0xFF353A4D),
    onSecondaryContainer = Color(0xFFE0E2F0),
    tertiary = Color(0xFFCBB8FF),
    tertiaryContainer = Color(0xFF4A2CB0),
    onTertiaryContainer = Color(0xFFEDE5FF),
    background = Color(0xFF101217),
    onBackground = Color(0xFFE4E5EC),
    surface = Color(0xFF101217),
    onSurface = Color(0xFFE4E5EC),
    surfaceVariant = Color(0xFF2C2F38),
    onSurfaceVariant = Color(0xFFA9ADBD),
    surfaceContainerLowest = Color(0xFF0B0D11),
    surfaceContainerLow = Color(0xFF181A20),
    surfaceContainer = Color(0xFF1C1E25),
    surfaceContainerHigh = Color(0xFF262830),
    surfaceContainerHighest = Color(0xFF30333B),
    outline = Color(0xFF8C90A1),
    outlineVariant = Color(0xFF2E313A),
    error = Color(0xFFFFB3B5),
    errorContainer = Color(0xFF7A1C24),
    onErrorContainer = Color(0xFFFFE2E3),
)

private val AppTypography = Typography().run {
    copy(
        headlineMedium = headlineMedium.copy(fontWeight = FontWeight.Bold),
        headlineSmall = headlineSmall.copy(fontWeight = FontWeight.SemiBold),
        titleLarge = titleLarge.copy(fontWeight = FontWeight.SemiBold),
        titleMedium = titleMedium.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = labelLarge.copy(fontWeight = FontWeight.SemiBold),
    )
}

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        typography = AppTypography,
        content = content,
    )
}
