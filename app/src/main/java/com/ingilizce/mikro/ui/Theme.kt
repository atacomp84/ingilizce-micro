package com.ingilizce.mikro.ui

import android.app.Activity
import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.core.view.WindowCompat
import com.ingilizce.mikro.data.AppSettings



/** User-chosen look; read by [AppTheme], written by the settings screen. */
object ThemeState {
    /** 0 = follow the system, 1 = light, 2 = dark. */
    var mode by mutableIntStateOf(0)
    var accent by mutableIntStateOf(0)

    fun load(c: Context) {
        val s = AppSettings.load(c)
        mode = s.themeMode
        accent = s.accent
    }
}

class Tones(
    val primary: Color,
    val onPrimary: Color,
    val container: Color,
    val onContainer: Color,
    val tertiary: Color,
    val tertiaryContainer: Color,
    val onTertiaryContainer: Color,
)

class Accent(
    val name: String,
    val gradStart: Color,
    val gradEnd: Color,
    val light: Tones,
    val dark: Tones,
)

private fun tones(p: Long, onP: Long, pc: Long, opc: Long, t: Long, tc: Long, otc: Long) =
    Tones(Color(p), Color(onP), Color(pc), Color(opc), Color(t), Color(tc), Color(otc))

/** Selectable palettes. Index 0 is the original indigo-violet look. */
val Accents = listOf(
    Accent(
        "Mavi-mor", Color(0xFF3B5BDB), Color(0xFF7048E8),
        light = tones(0xFF3B5BDB, 0xFFFFFFFF, 0xFFDFE5FF, 0xFF0B1B5E, 0xFF7048E8, 0xFFEDE5FF, 0xFF2A0E73),
        dark = tones(0xFFB3C1FF, 0xFF0F2470, 0xFF2A42A6, 0xFFDFE5FF, 0xFFCBB8FF, 0xFF4A2CB0, 0xFFEDE5FF),
    ),
    Accent(
        "Yeşil", Color(0xFF2B8A3E), Color(0xFF0CA678),
        light = tones(0xFF2B8A3E, 0xFFFFFFFF, 0xFFD3F9D8, 0xFF0B3D16, 0xFF0CA678, 0xFFC3FAE8, 0xFF04372A),
        dark = tones(0xFF8CE99A, 0xFF0B3D16, 0xFF237032, 0xFFD3F9D8, 0xFF63E6BE, 0xFF0B6B52, 0xFFC3FAE8),
    ),
    Accent(
        "Turuncu", Color(0xFFD9480F), Color(0xFFF59F00),
        light = tones(0xFFD9480F, 0xFFFFFFFF, 0xFFFFE8CC, 0xFF4A1D00, 0xFFF59F00, 0xFFFFF3BF, 0xFF4A3200),
        dark = tones(0xFFFFC078, 0xFF4A1D00, 0xFFA63F00, 0xFFFFE8CC, 0xFFFFD43B, 0xFF7A5400, 0xFFFFF3BF),
    ),
    Accent(
        "Pembe", Color(0xFFD6336C), Color(0xFFAE3EC9),
        light = tones(0xFFD6336C, 0xFFFFFFFF, 0xFFFFDEEB, 0xFF4D0A22, 0xFFAE3EC9, 0xFFF3D9FA, 0xFF3F0A52),
        dark = tones(0xFFFAA2C1, 0xFF4D0A22, 0xFFA61E4D, 0xFFFFDEEB, 0xFFE599F7, 0xFF7A2A94, 0xFFF3D9FA),
    ),
    Accent(
        "Turkuaz", Color(0xFF0B7285), Color(0xFF1971C2),
        light = tones(0xFF0B7285, 0xFFFFFFFF, 0xFFC5F6FA, 0xFF032E36, 0xFF1971C2, 0xFFD0EBFF, 0xFF062A4D),
        dark = tones(0xFF66D9E8, 0xFF032E36, 0xFF0C5A69, 0xFFC5F6FA, 0xFF74C0FC, 0xFF1864AB, 0xFFD0EBFF),
    ),
    Accent(
        "Kırmızı", Color(0xFFC92A2A), Color(0xFFD9480F),
        light = tones(0xFFC92A2A, 0xFFFFFFFF, 0xFFFFE3E3, 0xFF4A0808, 0xFFD9480F, 0xFFFFE8CC, 0xFF4A1D00),
        dark = tones(0xFFFFA8A8, 0xFF4A0808, 0xFF9C1F1F, 0xFFFFE3E3, 0xFFFFC078, 0xFFA63F00, 0xFFFFE8CC),
    ),
)

fun accentOf(index: Int): Accent = Accents.getOrElse(index) { Accents[0] }

/** Brand gradient used by the flashcard; follows the chosen accent. */
@Composable
fun heroBrush(): Brush {
    val a = accentOf(ThemeState.accent)
    return Brush.linearGradient(listOf(a.gradStart, a.gradEnd))
}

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
    val dark = when (ThemeState.mode) {
        1 -> false
        2 -> true
        else -> isSystemInDarkTheme()
    }
    val accent = accentOf(ThemeState.accent)
    val t = if (dark) accent.dark else accent.light
    val scheme = (if (dark) DarkColors else LightColors).copy(
        primary = t.primary,
        onPrimary = t.onPrimary,
        primaryContainer = t.container,
        onPrimaryContainer = t.onContainer,
        tertiary = t.tertiary,
        tertiaryContainer = t.tertiaryContainer,
        onTertiaryContainer = t.onTertiaryContainer,
    )

    // Keep status/navigation bar icons readable when the chosen mode differs from the system's.
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !dark
                controller.isAppearanceLightNavigationBars = !dark
            }
        }
    }

    MaterialTheme(
        colorScheme = scheme,
        typography = AppTypography,
        content = content,
    )
}
