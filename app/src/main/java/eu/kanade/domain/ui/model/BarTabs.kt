package eu.kanade.domain.ui.model

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import eu.kanade.tachiyomi.ui.home.TopLevelRoute
import mihon.app.di.appGraph
import tachiyomi.presentation.core.util.collectAsState

/** @property isFixed always in the bar. */
enum class BarTab(val route: TopLevelRoute, val isFixed: Boolean = false) {
    HOME(TopLevelRoute.Home),
    ANIME(TopLevelRoute.AnimeLibrary, isFixed = true),
    MANGA(TopLevelRoute.MangaLibrary),
    UPDATES(TopLevelRoute.Updates),
    HISTORY(TopLevelRoute.History),
    BROWSE(TopLevelRoute.Browse),
    MORE(TopLevelRoute.More, isFixed = true),
}

/**
 * @property inBar the main tabs in the bar.
 * @property inMore the ones that are opened from the More tab instead.
 */
data class BarTabs(
    val inBar: List<TopLevelRoute>,
    val inMore: List<TopLevelRoute>,
)

/**
 * @param chosen names of the tabs the user wants in the bar. While it's empty the older settings decide, which are all
 * the other parameters.
 */
internal fun barTabs(
    chosen: Set<String>,
    navStyle: NavStyle,
    showHome: Boolean,
    showUpdates: Boolean,
    showHistory: Boolean,
): BarTabs {
    val (inBar, inMore) = BarTab.entries.partition { tab ->
        when {
            tab.isFixed -> true
            chosen.isNotEmpty() -> tab.name in chosen
            tab in navStyle.moreTabs -> false
            tab == BarTab.HOME -> showHome
            tab == BarTab.UPDATES -> showUpdates
            tab == BarTab.HISTORY -> showHistory
            else -> true
        }
    }
    return BarTabs(inBar = inBar.map { it.route }, inMore = inMore.map { it.route })
}

@Composable
fun rememberBarTabs(): BarTabs {
    val context = LocalContext.current
    val uiPreferences = remember(context) { context.appGraph.uiPreferences }
    val chosen by uiPreferences.barTabs.collectAsState()
    val navStyle by uiPreferences.navStyle.collectAsState()
    val showHome by uiPreferences.showHomeTab.collectAsState()
    val showUpdates by uiPreferences.showNavUpdates.collectAsState()
    val showHistory by uiPreferences.showNavHistory.collectAsState()
    return remember(chosen, navStyle, showHome, showUpdates, showHistory) {
        barTabs(chosen, navStyle, showHome, showUpdates, showHistory)
    }
}
