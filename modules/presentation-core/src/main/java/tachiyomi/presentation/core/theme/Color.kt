package tachiyomi.presentation.core.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val ColorScheme.active: Color
    @Composable
    get() {
        return if (isSystemInDarkTheme()) Color(255, 235, 59) else Color(255, 193, 7)
    }

/** The red of buttons in the dark Animega theme. It suits white text, but is too dark for small text itself. */
val AnimegaRed = Color(0xFFE23B32)

private val AnimegaTextRed = Color(0xFFFF857A)

/** The color of small text and icons on a plain background. Buttons and other areas are filled with primary. */
val ColorScheme.accent: Color
    get() = if (primary == AnimegaRed) AnimegaTextRed else primary
