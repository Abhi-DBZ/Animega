package eu.kanade.presentation.theme.colorscheme

import androidx.compose.ui.graphics.Color
import com.materialkolor.PaletteStyle

/** Soft colors around one [seed]. They are only worked out once they're needed. */
internal class CalmColorScheme(
    private val seed: Color,
    private val style: PaletteStyle = PaletteStyle.TonalSpot,
) : BaseColorScheme() {

    override val darkScheme by lazy { generate(isDark = true) }

    override val lightScheme by lazy { generate(isDark = false) }

    private fun generate(isDark: Boolean) = CustomCompatColorScheme.generateColorSchemeFromSeed(
        seed = seed,
        dark = isDark,
        style = style,
    )
}
