package eu.kanade.presentation.browse.manga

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
import eu.kanade.presentation.browse.components.CoverRowSkeleton
import eu.kanade.presentation.browse.components.GlobalSearchBar
import eu.kanade.presentation.browse.manga.components.GlobalMangaSearchCardRow
import eu.kanade.presentation.browse.manga.components.GlobalMangaSearchToolbar
import eu.kanade.tachiyomi.source.CatalogueSource
import eu.kanade.tachiyomi.ui.browse.manga.source.globalsearch.MangaSearchItemResult
import eu.kanade.tachiyomi.ui.browse.manga.source.globalsearch.MangaSearchViewModel
import eu.kanade.tachiyomi.ui.browse.manga.source.globalsearch.MangaSourceFilter
import eu.kanade.tachiyomi.util.system.LocaleHelper
import tachiyomi.domain.entries.manga.model.Manga
import tachiyomi.presentation.core.components.material.PullRefresh
import tachiyomi.presentation.core.components.material.Scaffold

@Composable
fun GlobalMangaSearchScreen(
    state: MangaSearchViewModel.State,
    navigateUp: () -> Unit,
    onChangeSearchQuery: (String?) -> Unit,
    onSearch: (String) -> Unit,
    onChangeSearchFilter: (MangaSourceFilter) -> Unit,
    onToggleResults: () -> Unit,
    onRefresh: () -> Unit,
    onRetrySource: (CatalogueSource) -> Unit,
    onOpenSite: (CatalogueSource) -> Unit,
    getManga: @Composable (Manga) -> State<Manga>,
    onClickSource: (CatalogueSource) -> Unit,
    onClickItem: (Manga) -> Unit,
    onLongClickItem: (Manga) -> Unit,
) {
    Scaffold(
        topBar = {
            GlobalMangaSearchToolbar(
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
                failed = state.items.count { it.value is MangaSearchItemResult.Error },
                onSearchAll = { onChangeSearchFilter(MangaSourceFilter.All) }
                    .takeIf { state.sourceFilter == MangaSourceFilter.PinnedOnly },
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
            getManga = getManga,
            onClickSource = onClickSource,
            onClickItem = onClickItem,
            onLongClickItem = onLongClickItem,
        )
    }
}

@Composable
internal fun GlobalSearchContent(
    items: Map<CatalogueSource, MangaSearchItemResult>,
    isRefreshing: Boolean,
    canRefresh: Boolean,
    onRefresh: () -> Unit,
    onRetrySource: (CatalogueSource) -> Unit,
    onOpenSite: (CatalogueSource) -> Unit,
    contentPadding: PaddingValues,
    getManga: @Composable (Manga) -> State<Manga>,
    onClickSource: (CatalogueSource) -> Unit,
    onClickItem: (Manga) -> Unit,
    onLongClickItem: (Manga) -> Unit,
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
                        resultCount = (result as? MangaSearchItemResult.Success)?.result?.size,
                        onClick = { onClickSource(source) },
                        modifier = Modifier.animateItem(),
                    ) {
                        when (result) {
                            MangaSearchItemResult.Loading -> {
                                CoverRowSkeleton()
                            }

                            is MangaSearchItemResult.Success -> {
                                GlobalMangaSearchCardRow(
                                    titles = result.result,
                                    getManga = getManga,
                                    onClick = onClickItem,
                                    onLongClick = onLongClickItem,
                                )
                            }

                            is MangaSearchItemResult.Error -> {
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
