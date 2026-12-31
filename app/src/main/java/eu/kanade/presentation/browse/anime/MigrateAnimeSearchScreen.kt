package eu.kanade.presentation.browse.anime

import androidx.compose.material3.FabPosition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import eu.kanade.presentation.browse.anime.components.GlobalAnimeSearchToolbar
import eu.kanade.presentation.browse.components.GlobalSearchBar
import eu.kanade.tachiyomi.animesource.AnimeCatalogueSource
import eu.kanade.tachiyomi.animesource.AnimeSource
import eu.kanade.tachiyomi.ui.browse.anime.source.globalsearch.AnimeSearchViewModel
import eu.kanade.tachiyomi.ui.browse.anime.source.globalsearch.AnimeSourceFilter
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.presentation.core.components.material.Scaffold

@Composable
fun MigrateAnimeSearchScreen(
    state: AnimeSearchViewModel.State,
    fromSourceId: Long?,
    navigateUp: () -> Unit,
    onChangeSearchQuery: (String?) -> Unit,
    onSearch: (String) -> Unit,
    onChangeSearchFilter: (AnimeSourceFilter) -> Unit,
    onToggleResults: () -> Unit,
    onRefresh: () -> Unit,
    onRetrySource: (AnimeSource) -> Unit,
    onOpenSite: (AnimeSource) -> Unit,
    getAnime: @Composable (Anime) -> State<Anime>,
    onClickSource: (AnimeSource) -> Unit,
    onClickItem: (Anime) -> Unit,
    onLongClickItem: (Anime) -> Unit,
) {
    Scaffold(
        topBar = {
            GlobalAnimeSearchToolbar(
                progress = state.progress,
                total = state.total,
                sourceFilter = state.sourceFilter,
                onChangeSearchFilter = onChangeSearchFilter,
                onlyShowHasResults = state.onlyShowHasResults,
                onToggleResults = onToggleResults,
            )
        },
        floatingActionButton = {
            GlobalSearchBar(
                searchQuery = state.searchQuery,
                onSearchQueryChange = onChangeSearchQuery,
                onSearch = onSearch,
                navigateUp = navigateUp,
                canRefresh = state.total > 0,
                onRefresh = onRefresh,
                opensKeyboard = false,
            )
        },
        floatingActionButtonPosition = FabPosition.Center,
    ) { paddingValues ->
        GlobalSearchContent(
            fromSourceId = fromSourceId,
            items = state.filteredItems,
            isRefreshing = state.isRefreshing,
            canRefresh = state.total > 0,
            onRefresh = onRefresh,
            onRetrySource = onRetrySource,
            onOpenSite = onOpenSite,
            contentPadding = paddingValues,
            getAnime = getAnime,
            onClickSource = onClickSource,
            onClickItem = onClickItem,
            onLongClickItem = onLongClickItem,
        )
    }
}
