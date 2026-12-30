package eu.kanade.tachiyomi.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.domain.ui.model.BarStyle
import eu.kanade.presentation.browse.components.SourceTabsVisibility
import eu.kanade.presentation.browse.components.rememberSourceTabsVisibility
import eu.kanade.presentation.components.BarToolsHost

/** What a bar that floats over the pages and the pages have to know about each other. */
@Stable
internal class FloatingBarState(
    val style: BarStyle,
    private val hidesOnScroll: Boolean,
    val scroll: SourceTabsVisibility,
    private val density: Density,
) {
    val toolsHost = BarToolsHost(style)

    val isFolded get() = style == BarStyle.FOLDING && !scroll.isVisible

    val isScrolledAway get() = style != BarStyle.FOLDING && hidesOnScroll && !scroll.isVisible

    val isSearching get() = toolsHost.tools?.isSearching == true

    // By what is in the bar, so the pages know its height at once when the same bar comes back
    private val heights = mutableStateMapOf<Any, Int>()

    var miniPlayerHeight by mutableIntStateOf(0)

    @Composable
    private fun content(tabCount: Int): Any =
        Triple(toolsHost.tools != null, tabCount, LocalConfiguration.current.orientation)

    /** Keeps the full height of the bar, not the one it has while folded. */
    @Composable
    fun measure(tabCount: Int): Modifier {
        val content = content(tabCount)
        return Modifier.onSizeChanged { heights[content] = maxOf(heights[content] ?: 0, it.height) }
    }

    /**
     * How much of the pages the bar covers. It stays the same while the bar is folded or scrolled away, as the lists
     * would jump otherwise.
     */
    @Composable
    fun room(isShown: Boolean, tabCount: Int): Dp {
        if (!isShown || isSearching) return 0.dp
        val height = heights[content(tabCount)] ?: heights.values.maxOrNull() ?: 0
        return with(density) { (height + miniPlayerHeight).toDp() }
    }
}

@Composable
internal fun rememberFloatingBarState(style: BarStyle, hidesOnScroll: Boolean, openTab: Any): FloatingBarState {
    val scroll = rememberSourceTabsVisibility(shownList = openTab)
    val density = LocalDensity.current
    return remember(style, hidesOnScroll, scroll, density) { FloatingBarState(style, hidesOnScroll, scroll, density) }
}

/**
 * @param isShown false while titles are selected, as the actions for them take the place of the bar.
 * @param miniPlayer what plays on the TV, null if nothing does.
 */
@Composable
internal fun FloatingHomeBar(
    state: FloatingBarState,
    isShown: Boolean,
    tabs: HomeBarTabs,
    onSearch: () -> Unit,
    alwaysShowLabel: Boolean,
    miniPlayer: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val hasRoom = isShown && !state.isSearching
    val isBarShown = hasRoom && !state.isScrolledAway
    if (miniPlayer == null) {
        LaunchedEffect(state) { state.miniPlayerHeight = 0 }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        if (miniPlayer != null && hasRoom) {
            Box(
                modifier = Modifier
                    .onSizeChanged { state.miniPlayerHeight = it.height }
                    .padding(start = 12.dp, end = 12.dp, bottom = 8.dp)
                    .clip(RoundedCornerShape(20.dp)),
            ) {
                miniPlayer()
            }
        }
        AnimatedVisibility(
            visible = isBarShown,
            enter = fadeIn() + slideInVertically { it } + expandVertically(),
            exit = fadeOut() + slideOutVertically { it } + shrinkVertically(),
        ) {
            HomeBar(
                style = state.style,
                tabs = tabs,
                tools = state.toolsHost.tools,
                onSearch = onSearch,
                alwaysShowLabel = alwaysShowLabel,
                modifier = state.measure(tabs.routes.size),
                isFolded = state.isFolded,
                onUnfold = state.scroll::show,
            )
        }
        if (miniPlayer != null && hasRoom && !isBarShown) {
            Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
        }
    }
}
