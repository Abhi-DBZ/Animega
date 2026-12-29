package eu.kanade.presentation.theme

import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.RippleConfiguration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.materialkolor.PaletteStyle
import eu.kanade.domain.ui.model.AppTheme
import eu.kanade.presentation.library.components.LocalCoverCorner
import eu.kanade.presentation.theme.colorscheme.AnimegaColorScheme
import eu.kanade.presentation.theme.colorscheme.BaseColorScheme
import eu.kanade.presentation.theme.colorscheme.CalmColorScheme
import eu.kanade.presentation.theme.colorscheme.CustomColorScheme
import eu.kanade.presentation.theme.colorscheme.MonetColorScheme
import eu.kanade.presentation.theme.colorscheme.MonochromeColorScheme
import eu.kanade.presentation.theme.colorscheme.TachiyomiColorScheme
import mihon.app.di.appGraph
import tachiyomi.presentation.core.util.collectAsState

@Composable
fun TachiyomiTheme(
    appTheme: AppTheme? = null,
    amoled: Boolean? = null,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val uiPreferences = remember { context.appGraph.uiPreferences }
    val coverCorner by remember { context.appGraph.libraryPreferences.coverCorner }.collectAsState()
    BaseTachiyomiTheme(
        appTheme = appTheme ?: uiPreferences.appTheme.get(),
        isAmoled = amoled ?: uiPreferences.themeDarkAmoled.get(),
    ) {
        CompositionLocalProvider(LocalCoverCorner provides coverCorner.dp, content = content)
    }
}

@Composable
fun TachiyomiPreviewTheme(
    appTheme: AppTheme = AppTheme.DEFAULT,
    isAmoled: Boolean = false,
    content: @Composable () -> Unit,
) = BaseTachiyomiTheme(appTheme, isAmoled, content)

@Composable
private fun BaseTachiyomiTheme(
    appTheme: AppTheme,
    isAmoled: Boolean,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val isDark = isSystemInDarkTheme()
    MaterialExpressiveTheme(
        colorScheme = remember(appTheme, isDark, isAmoled) {
            getThemeColorScheme(
                context = context,
                appTheme = appTheme,
                isDark = isDark,
                isAmoled = isAmoled,
            )
        },
        content = content,
    )
}

private fun getThemeColorScheme(
    context: Context,
    appTheme: AppTheme,
    isDark: Boolean,
    isAmoled: Boolean,
): ColorScheme {
    val uiPreferences = context.appGraph.uiPreferences
    val colorScheme = if (appTheme == AppTheme.MONET) {
        MonetColorScheme(context)
    } else if (appTheme == AppTheme.CUSTOM) {
        CustomColorScheme(uiPreferences)
    } else {
        colorSchemes.getOrDefault(appTheme, TachiyomiColorScheme)
    }
    return colorScheme.getColorScheme(
        isDark = isDark,
        isAmoled = isAmoled,
    )
}

private const val RIPPLE_DRAGGED_ALPHA = .1f
private const val RIPPLE_FOCUSED_ALPHA = .1f
private const val RIPPLE_HOVERED_ALPHA = .1f
private const val RIPPLE_PRESSED_ALPHA = .1f

@Suppress("DEPRECATION")
val playerRippleConfiguration
    @Composable get() = RippleConfiguration(
        color = if (isSystemInDarkTheme()) Color.White else Color.Black,
        rippleAlpha = RippleAlpha(
            draggedAlpha = RIPPLE_DRAGGED_ALPHA,
            focusedAlpha = RIPPLE_FOCUSED_ALPHA,
            hoveredAlpha = RIPPLE_HOVERED_ALPHA,
            pressedAlpha = RIPPLE_PRESSED_ALPHA,
        ),
    )

private val colorSchemes: Map<AppTheme, BaseColorScheme> = mapOf(
    AppTheme.ANIMEGA to AnimegaColorScheme,
    AppTheme.DEFAULT to TachiyomiColorScheme,
    AppTheme.MONOCHROME to MonochromeColorScheme,
    AppTheme.GRAPHITE to CalmColorScheme(Color(0xFF7A7F87), PaletteStyle.Neutral),
    AppTheme.MOCHA to CalmColorScheme(Color(0xFF8B6F5C), PaletteStyle.Neutral),
    AppTheme.SLATE to CalmColorScheme(Color(0xFF607D9B)),
    AppTheme.OCEAN to CalmColorScheme(Color(0xFF3F7FA6)),
    AppTheme.MIST to CalmColorScheme(Color(0xFF5E9094)),
    AppTheme.TEAL to CalmColorScheme(Color(0xFF3C8C80)),
    AppTheme.SAGE to CalmColorScheme(Color(0xFF6F8F72)),
    AppTheme.OLIVE to CalmColorScheme(Color(0xFF86894E)),
    AppTheme.SAND to CalmColorScheme(Color(0xFFA08A5B)),
    AppTheme.HONEY to CalmColorScheme(Color(0xFFB98A3A)),
    AppTheme.CLAY to CalmColorScheme(Color(0xFFA8745C)),
    AppTheme.CORAL to CalmColorScheme(Color(0xFFC46F62)),
    AppTheme.ROSE to CalmColorScheme(Color(0xFFA66F7E)),
    AppTheme.PLUM to CalmColorScheme(Color(0xFF94628F)),
    AppTheme.LILAC to CalmColorScheme(Color(0xFF8577A6)),
    AppTheme.INDIGO to CalmColorScheme(Color(0xFF6470B0)),
)
