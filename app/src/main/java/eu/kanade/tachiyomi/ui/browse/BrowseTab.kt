package eu.kanade.tachiyomi.ui.browse

import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.navigation3.runtime.result.ResultEffect
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.core.preference.asState
import eu.kanade.presentation.browse.SourceSearchField
import eu.kanade.presentation.components.TabbedScreen
import eu.kanade.tachiyomi.ui.browse.anime.source.animeSourcesTab
import eu.kanade.tachiyomi.ui.browse.feed.FeedScreenModel
import eu.kanade.tachiyomi.ui.browse.feed.feedTab
import eu.kanade.tachiyomi.ui.browse.manga.source.mangaSourcesTab
import eu.kanade.tachiyomi.ui.home.TopLevelRoute
import eu.kanade.tachiyomi.ui.main.MainActivity
import mihon.app.di.appGraph
import mihon.core.navigation.GlobalAnimeSearchRoute
import mihon.core.navigation.GlobalMangaSearchRoute
import mihon.core.navigation.LocalNavigator
import tachiyomi.i18n.MR

/** The sources to browse. Their extensions and the migration have their own pages, opened from the end of the lists. */
@Composable
fun BrowseTab() {
    val navigator = LocalNavigator.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // SY -->
    val uiPreferences = remember { context.appGraph.uiPreferences }
    val hideFeedTab by remember { uiPreferences.hideFeedTab.asState(scope) }
    val feedTabInFront by remember { uiPreferences.feedTabInFront.asState(scope) }
    // SY <--

    // KMK -->
    val feedScreenModel = metroViewModel<FeedScreenModel>()
    // KMK <--

    val sourceTabs = listOf(animeSourcesTab(), mangaSourcesTab())
    val feedTabs = if (hideFeedTab) emptyList() else listOf(feedTab(feedScreenModel))
    val tabs = if (feedTabInFront) feedTabs + sourceTabs else sourceTabs + feedTabs
    val state = rememberPagerState { tabs.size }

    fun searchSources() {
        val mangaPage = if (feedTabInFront) feedTabs.size + 1 else 1
        navigator.push(if (state.currentPage == mangaPage) GlobalMangaSearchRoute() else GlobalAnimeSearchRoute())
    }

    TabbedScreen(
        titleRes = MR.strings.browse,
        tabs = tabs,
        state = state,
        segmentedTabs = true,
        // KMK -->
        feedScreenModel = feedScreenModel,
        // KMK <--
        aboveTabs = { SourceSearchField(onClick = ::searchSources) },
    )

    ResultEffect<Unit>(resultKey = TopLevelRoute.Browse.reselectEventKey) { searchSources() }

    LaunchedEffect(Unit) {
        (context as? MainActivity)?.ready = true
    }
}
