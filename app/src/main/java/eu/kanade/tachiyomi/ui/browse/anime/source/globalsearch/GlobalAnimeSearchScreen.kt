package eu.kanade.tachiyomi.ui.browse.anime.source.globalsearch

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import eu.kanade.core.util.ifAnimeSourcesLoaded
import eu.kanade.presentation.browse.FindingTitleScreen
import eu.kanade.presentation.browse.anime.GlobalAnimeSearchScreen
import eu.kanade.tachiyomi.animesource.online.AnimeHttpSource
import mihon.core.navigation.AnimeRoute
import mihon.core.navigation.BrowseAnimeSourceRoute
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.WebViewRoute
import tachiyomi.presentation.core.screens.LoadingScreen

@Composable
fun GlobalAnimeSearchScreen(
    searchQuery: String = "",
    extensionFilter: String? = null,
    titles: List<String> = emptyList(),
) {
    if (!ifAnimeSourcesLoaded()) {
        LoadingScreen()
        return
    }

    val navigator = LocalNavigator.current

    val viewModel = assistedMetroViewModel<GlobalAnimeSearchViewModel, GlobalAnimeSearchViewModel.Factory> {
        create(searchQuery, extensionFilter, titles)
    }
    val state by viewModel.state.collectAsState()
    val finding by viewModel.finding.collectAsState()
    val foundId by viewModel.foundId.collectAsState()

    if (finding) {
        LaunchedEffect(foundId) {
            foundId?.let { navigator.replace(AnimeRoute(it, true)) }
        }
        FindingTitleScreen(
            title = searchQuery,
            navigateUp = navigator::pop,
            onShowResults = viewModel::showResults,
        )
        return
    }

    var showSingleLoadingScreen by remember {
        mutableStateOf(
            searchQuery.isNotEmpty() && !extensionFilter.isNullOrEmpty() && state.total == 1,
        )
    }

    if (showSingleLoadingScreen) {
        LoadingScreen()

        LaunchedEffect(state.items) {
            when (val result = state.items.values.singleOrNull()) {
                AnimeSearchItemResult.Loading -> return@LaunchedEffect

                is AnimeSearchItemResult.Success -> {
                    val anime = result.result.singleOrNull()
                    if (anime != null) {
                        navigator.replace(AnimeRoute(anime.id, true))
                    } else {
                        // Backoff to result screen
                        showSingleLoadingScreen = false
                    }
                }

                else -> showSingleLoadingScreen = false
            }
        }

        return
    }

    GlobalAnimeSearchScreen(
        state = state,
        navigateUp = navigator::pop,
        onChangeSearchQuery = viewModel::updateSearchQuery,
        onSearch = { viewModel.search() },
        getAnime = viewModel::getAnime,
        onChangeSearchFilter = viewModel::setSourceFilter,
        onToggleResults = viewModel::toggleFilterResults,
        onRefresh = viewModel::refresh,
        onRetrySource = viewModel::retry,
        onOpenSite = { source ->
            (source as? AnimeHttpSource)?.let {
                navigator.push(
                    WebViewRoute(
                        url = it.getHomeUrl(),
                        initialTitle = it.name,
                        sourceId = it.id,
                        closeWhenCleared = true,
                    ),
                )
            }
        },
        onClickSource = { source ->
            navigator.push(
                BrowseAnimeSourceRoute(
                    source.id,
                    viewModel.state.value.searchQuery,
                ),
            )
        },
        onClickItem = { navigator.push(AnimeRoute(it.id, true)) },
        onLongClickItem = { navigator.push(AnimeRoute(it.id, true)) },
    )
}
