package eu.kanade.presentation.browse.anime

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.FabPosition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import eu.kanade.presentation.browse.GlobalSearchEmptyScreen
import eu.kanade.presentation.browse.GlobalSearchErrorResultItem
import eu.kanade.presentation.browse.GlobalSearchResultItem
import eu.kanade.presentation.browse.anime.components.GlobalAnimeSearchCardRow
import eu.kanade.presentation.browse.anime.components.GlobalAnimeSearchToolbar
import eu.kanade.presentation.browse.components.CoverRowSkeleton
import eu.kanade.presentation.browse.components.GlobalSearchBar
import eu.kanade.tachiyomi.animesource.AnimeSource
import eu.kanade.tachiyomi.ui.browse.anime.source.globalsearch.AnimeSearchItemResult
import eu.kanade.tachiyomi.ui.browse.anime.source.globalsearch.AnimeSearchViewModel
import eu.kanade.tachiyomi.ui.browse.anime.source.globalsearch.AnimeSourceFilter
import eu.kanade.tachiyomi.util.system.LocaleHelper
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.presentation.core.components.material.PullRefresh
import tachiyomi.presentation.core.components.material.Scaffold

@Composable
fun GlobalAnimeSearchScreen(
    state: AnimeSearchViewModel.State,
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
            )
        },
        floatingActionButtonPosition = FabPosition.Center,
    ) { paddingValues ->
        if (state.filteredItems.isEmpty() && !state.isSearching && state.hasSearched) {
            GlobalSearchEmptyScreen(
                total = state.total,
                failed = state.items.count { it.value is AnimeSearchItemResult.Error },
                onSearchAll = { onChangeSearchFilter(AnimeSourceFilter.All) }
                    .takeIf { state.sourceFilter == AnimeSourceFilter.PinnedOnly },
                onRetry = onRefresh,
                onShowFailed = onToggleResults,
                modifier = Modifier.padding(paddingValues),
            )
            return@Scaffold
        }
        GlobalSearchContent(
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

@Composable
internal fun GlobalSearchContent(
    items: Map<AnimeSource, AnimeSearchItemResult>,
    isRefreshing: Boolean,
    canRefresh: Boolean,
    onRefresh: () -> Unit,
    onRetrySource: (AnimeSource) -> Unit,
    onOpenSite: (AnimeSource) -> Unit,
    contentPadding: PaddingValues,
    getAnime: @Composable (Anime) -> State<Anime>,
    onClickSource: (AnimeSource) -> Unit,
    onClickItem: (Anime) -> Unit,
    onLongClickItem: (Anime) -> Unit,
    fromSourceId: Long? = null,
) {
    PullRefresh(
        refreshing = isRefreshing,
        enabled = canRefresh,
        onRefresh = onRefresh,
        indicatorPadding = contentPadding,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
        ) {
            items.forEach { (source, result) ->
                item(key = source.id) {
                    GlobalSearchResultItem(
                        title = fromSourceId?.let {
                            "▶ ${source.name}".takeIf { source.id == fromSourceId }
                        } ?: source.name,
                        subtitle = LocaleHelper.getLocalizedDisplayName(source.lang),
                        resultCount = (result as? AnimeSearchItemResult.Success)?.result?.size,
                        onClick = { onClickSource(source) },
                        modifier = Modifier.animateItem(),
                    ) {
                        when (result) {
                            AnimeSearchItemResult.Loading -> {
                                CoverRowSkeleton()
                            }

                            is AnimeSearchItemResult.Success -> {
                                GlobalAnimeSearchCardRow(
                                    titles = result.result,
                                    getAnime = getAnime,
                                    onClick = onClickItem,
                                    onLongClick = onLongClickItem,
                                )
                            }

                            is AnimeSearchItemResult.Error -> {
                                GlobalSearchErrorResultItem(
                                    error = result.throwable,
                                    onRetry = { onRetrySource(source) },
                                    onOpenSite = { onOpenSite(source) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
