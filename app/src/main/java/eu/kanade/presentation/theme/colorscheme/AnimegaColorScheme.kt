package eu.kanade.presentation.theme.colorscheme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import tachiyomi.presentation.core.theme.AnimegaRed

/** The colors of the app icon: black, white and red. */
internal object AnimegaColorScheme : BaseColorScheme() {

    override val darkScheme = darkColorScheme(
        primary = AnimegaRed,
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFF5C1D19),
        onPrimaryContainer = Color(0xFFFFFFFF),
        secondary = Color(0xFFC9CBD1),
        onSecondary = Color(0xFF1F2023),
        secondaryContainer = Color(0xFF34353A),
        onSecondaryContainer = Color(0xFFFFFFFF),
        tertiary = Color(0xFFE3E4E8),
        onTertiary = Color(0xFF1F2023),
        tertiaryContainer = Color(0xFF3D3E44),
        onTertiaryContainer = Color(0xFFFFFFFF),
        background = Color(0xFF111214),
        onBackground = Color(0xFFFFFFFF),
        surface = Color(0xFF111214),
        onSurface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFF2C2D31),
        onSurfaceVariant = Color(0xFFBFC1C7),
        surfaceTint = Color(0xFFE23B32),
        outline = Color(0xFF85878E),
        outlineVariant = Color(0xFF3D3E44),
        inverseSurface = Color(0xFFE9E9EC),
        inverseOnSurface = Color(0xFF1F2023),
        inversePrimary = Color(0xFFC5352C),
        surfaceDim = Color(0xFF111214),
        surfaceBright = Color(0xFF38393E),
        surfaceContainerLowest = Color(0xFF0C0D0E),
        surfaceContainerLow = Color(0xFF17181A),
        surfaceContainer = Color(0xFF1B1C1F),
        surfaceContainerHigh = Color(0xFF242529),
        surfaceContainerHighest = Color(0xFF2C2D31),
    )

    override val lightScheme = lightColorScheme(
        primary = Color(0xFFC5352C),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFFFDAD5),
        onPrimaryContainer = Color(0xFF5A1510),
        secondary = Color(0xFF5D5F66),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFE0E0E4),
        onSecondaryContainer = Color(0xFF111214),
        tertiary = Color(0xFF3D3E44),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFD5D6DB),
        onTertiaryContainer = Color(0xFF111214),
        background = Color(0xFFFAFAFB),
        onBackground = Color(0xFF111214),
        surface = Color(0xFFFAFAFB),
        onSurface = Color(0xFF111214),
        surfaceVariant = Color(0xFFE0E0E4),
        onSurfaceVariant = Color(0xFF5D5F66),
        surfaceTint = Color(0xFFC5352C),
        outline = Color(0xFF7B7D84),
        outlineVariant = Color(0xFFCFCFD4),
        inverseSurface = Color(0xFF2C2D31),
        inverseOnSurface = Color(0xFFF4F4F6),
        inversePrimary = Color(0xFFFF857A),
        surfaceDim = Color(0xFFDCDCE0),
        surfaceBright = Color(0xFFFAFAFB),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF5F5F7),
        surfaceContainer = Color(0xFFEFEFF1),
        surfaceContainerHigh = Color(0xFFE8E8EB),
        surfaceContainerHighest = Color(0xFFE0E0E4),
    )
}
