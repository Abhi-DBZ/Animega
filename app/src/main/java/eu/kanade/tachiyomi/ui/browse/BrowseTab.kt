package eu.kanade.tachiyomi.ui.browse

import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.navigation3.runtime.result.ResultEffect
import eu.kanade.domain.ui.model.rememberBarTabs
import eu.kanade.presentation.components.TabbedScreen
import eu.kanade.tachiyomi.ui.browse.anime.source.animeSourcesTab
import eu.kanade.tachiyomi.ui.browse.manga.source.mangaSourcesTab
import eu.kanade.tachiyomi.ui.home.TopLevelRoute
import eu.kanade.tachiyomi.ui.main.MainActivity
import mihon.core.navigation.GlobalAnimeSearchRoute
import mihon.core.navigation.GlobalMangaSearchRoute
import mihon.core.navigation.LocalNavigator
import tachiyomi.i18n.MR

/** The sources to browse. Their extensions and the migration have their own pages, opened from the end of the lists. */
@Composable
fun BrowseTab() {
    val navigator = LocalNavigator.current
    val context = LocalContext.current
    val fromMore = TopLevelRoute.Browse in rememberBarTabs().inMore
    val navigateUp: () -> Unit = { navigator.pop() }
    val tabs = listOf(animeSourcesTab(), mangaSourcesTab())
        .map { it.copy(navigateUp = navigateUp.takeIf { fromMore }) }
    val state = rememberPagerState { tabs.size }

    fun searchSources() {
        navigator.push(if (state.currentPage == 1) GlobalMangaSearchRoute() else GlobalAnimeSearchRoute())
    }

    TabbedScreen(
        titleRes = MR.strings.browse,
        tabs = tabs,
        state = state,
        segmentedTabs = true,
    )

    ResultEffect<Unit>(resultKey = TopLevelRoute.Browse.reselectEventKey) { searchSources() }

    LaunchedEffect(Unit) {
        (context as? MainActivity)?.ready = true
    }
}
