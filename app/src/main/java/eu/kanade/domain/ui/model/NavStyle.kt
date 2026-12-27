package eu.kanade.domain.ui.model

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import dev.icerock.moko.resources.StringResource
import eu.kanade.tachiyomi.ui.home.TopLevelRoute
import mihon.app.di.appGraph
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.util.collectAsState

@Composable
fun currentNavigationStyle(): NavStyle = LocalContext.current.appGraph.uiPreferences.navStyle.collectAsState().value

/**
 * @property moreTabs the tabs that are opened from the More tab instead of the bar.
 */
enum class NavStyle(
    val titleRes: StringResource,
    val moreTabs: List<TopLevelRoute>,
) {
    MOVE_UPDATES_AND_HISTORY_TO_MORE(
        titleRes = TLMR.strings.pref_bottom_nav_no_updates_history,
        moreTabs = listOf(TopLevelRoute.Updates, TopLevelRoute.History),
    ),
    SHOW_ALL_TABS(titleRes = TLMR.strings.pref_bottom_nav_all_tabs, moreTabs = emptyList()),
    MOVE_MANGA_TO_MORE(
        titleRes = AYMR.strings.pref_bottom_nav_no_manga,
        moreTabs = listOf(TopLevelRoute.MangaLibrary),
    ),
    MOVE_UPDATES_TO_MORE(
        titleRes = AYMR.strings.pref_bottom_nav_no_updates,
        moreTabs = listOf(TopLevelRoute.Updates),
    ),
    MOVE_HISTORY_TO_MORE(
        titleRes = AYMR.strings.pref_bottom_nav_no_history,
        moreTabs = listOf(TopLevelRoute.History),
    ),
    MOVE_BROWSE_TO_MORE(
        titleRes = AYMR.strings.pref_bottom_nav_no_browse,
        moreTabs = listOf(TopLevelRoute.Browse),
    ),
    ;

    val tabs: List<TopLevelRoute>
        get() {
            return listOf(
                TopLevelRoute.Home,
                TopLevelRoute.AnimeLibrary,
                TopLevelRoute.MangaLibrary,
                TopLevelRoute.Updates,
                TopLevelRoute.History,
                TopLevelRoute.Browse,
                TopLevelRoute.More,
            ) - moreTabs.toSet()
        }
}
