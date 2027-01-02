package eu.kanade.tachiyomi.ui.browse

import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.browse.components.ExtensionFilterSheet
import eu.kanade.presentation.browse.components.SourceFilterButton
import eu.kanade.presentation.components.FloatingSearchBar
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

    // Hoisted for the search and the filters, which float over both pages
    val animeViewModel = metroViewModel<AnimeExtensionsViewModel>()
    val animeSearchQuery by animeViewModel.searchQuery.collectAsStateWithLifecycle()
    val animeFilters by animeViewModel.filters.collectAsStateWithLifecycle()
    val mangaViewModel = metroViewModel<MangaExtensionsViewModel>()
    val mangaSearchQuery by mangaViewModel.searchQuery.collectAsStateWithLifecycle()
    val mangaFilters by mangaViewModel.filters.collectAsStateWithLifecycle()

    var isFilterOpen by rememberSaveable { mutableStateOf(false) }

    val tabs = listOf(
        animeExtensionsTab(animeViewModel, onOpenFilter = { isFilterOpen = true }).copy(
            titleRes = AYMR.strings.label_anime,
            navigateUp = navigator::pop,
        ),
        mangaExtensionsTab(mangaViewModel, onOpenFilter = { isFilterOpen = true }).copy(
            titleRes = AYMR.strings.label_manga,
            navigateUp = navigator::pop,
        ),
    )
    val pagerState = rememberPagerState(initialPage = if (anime) 0 else 1) { tabs.size }
    val isAnimePage = pagerState.currentPage == 0
    val filters = if (isAnimePage) animeFilters else mangaFilters
    TabbedScreen(
        titleRes = MR.strings.label_extensions,
        tabs = tabs,
        state = pagerState,
        segmentedTabs = true,
        floatingActionButton = {
            FloatingSearchBar(
                searchQuery = if (isAnimePage) animeSearchQuery else mangaSearchQuery,
                onSearchQueryChange = if (isAnimePage) animeViewModel::search else mangaViewModel::search,
                sideButton = {
                    SourceFilterButton(
                        hasFilters = true,
                        onClick = { isFilterOpen = true },
                        activeCount = filters.activeCount,
                    )
                },
            )
        },
    )

    if (isFilterOpen) {
        ExtensionFilterSheet(
            filters = filters,
            onToggleStore = if (isAnimePage) animeViewModel::toggleStore else mangaViewModel::toggleStore,
            onToggleLanguage = if (isAnimePage) animeViewModel::toggleLanguage else mangaViewModel::toggleLanguage,
            onReset = if (isAnimePage) animeViewModel::clearStores else mangaViewModel::clearStores,
            onDismissRequest = { isFilterOpen = false },
        )
    }
}
