package eu.kanade.tachiyomi.ui.browse

import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.components.TabbedScreen
import eu.kanade.tachiyomi.ui.browse.anime.extension.AnimeExtensionsViewModel
import eu.kanade.tachiyomi.ui.browse.anime.extension.animeExtensionsTab
import eu.kanade.tachiyomi.ui.browse.manga.extension.MangaExtensionsViewModel
import eu.kanade.tachiyomi.ui.browse.manga.extension.mangaExtensionsTab
import mihon.core.navigation.LocalNavigator
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR

/** The extensions for anime and manga to install, update and remove. Opens with those for [anime] or else for manga. */
@Composable
fun ExtensionsScreen(anime: Boolean) {
    val navigator = LocalNavigator.current

    // Hoisted for the search in the toolbar
    val animeViewModel = metroViewModel<AnimeExtensionsViewModel>()
    val animeSearchQuery by animeViewModel.searchQuery.collectAsStateWithLifecycle()
    val mangaViewModel = metroViewModel<MangaExtensionsViewModel>()
    val mangaSearchQuery by mangaViewModel.searchQuery.collectAsStateWithLifecycle()

    val tabs = listOf(
        animeExtensionsTab(animeViewModel).copy(
            titleRes = AYMR.strings.label_anime,
            navigateUp = navigator::pop,
        ),
        mangaExtensionsTab(mangaViewModel).copy(
            titleRes = AYMR.strings.label_manga,
            navigateUp = navigator::pop,
        ),
    )
    TabbedScreen(
        titleRes = MR.strings.label_extensions,
        tabs = tabs,
        state = rememberPagerState(initialPage = if (anime) 0 else 1) { tabs.size },
        mangaSearchQuery = mangaSearchQuery,
        onChangeMangaSearchQuery = mangaViewModel::search,
        animeSearchQuery = animeSearchQuery,
        onChangeAnimeSearchQuery = animeViewModel::search,
        animeExtensionsTabIndex = 0,
        mangaExtensionsTabIndex = 1,
        segmentedTabs = true,
        feedScreenModel = metroViewModel(),
    )
}
