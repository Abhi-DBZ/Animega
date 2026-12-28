package eu.kanade.presentation.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import eu.kanade.domain.history.HistoryMedia
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.aniListCoverTitle
import eu.kanade.presentation.components.libraryCoverTitle
import eu.kanade.tachiyomi.data.home.AniListMedia
import eu.kanade.tachiyomi.ui.home.GenreScreenModel
import mihon.core.navigation.AnimeRoute
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.MangaRoute
import mihon.core.navigation.TitleInfoRoute
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.screens.EmptyScreenAction
import tachiyomi.presentation.core.screens.LoadingScreen
import tachiyomi.presentation.core.util.plus

/** The most popular anime or manga of a genre. More are loaded towards the end of the list. */
@Composable
fun GenreScreen(genre: String, media: HistoryMedia) {
    val navigator = LocalNavigator.current
    val screenModel = assistedMetroViewModel<GenreScreenModel, GenreScreenModel.Factory> { create(genre, media) }
    val state by screenModel.state.collectAsState()

    fun open(item: AniListMedia) {
        val libraryId = state.libraryIds[item.id]
        navigator.push(
            when {
                libraryId == null -> TitleInfoRoute(item.id, anime = media == HistoryMedia.Anime)
                media == HistoryMedia.Anime -> AnimeRoute(libraryId)
                else -> MangaRoute(libraryId)
            },
        )
    }

    Scaffold(
        topBar = { scrollBehavior ->
            AppBar(
                title = genre,
                subtitle = stringResource(
                    when (media) {
                        HistoryMedia.Anime -> AYMR.strings.label_anime
                        HistoryMedia.Manga -> AYMR.strings.label_manga
                    },
                ),
                navigateUp = navigator::pop,
                scrollBehavior = scrollBehavior,
            )
        },
    ) { contentPadding ->
        when {
            state.items.isNotEmpty() -> GenreGrid(
                state = state,
                media = media,
                contentPadding = contentPadding,
                onLoadMore = screenModel::loadMore,
                onOpen = ::open,
            )

            state.hasFailed -> EmptyScreen(
                stringRes = TLMR.strings.title_search_failed,
                modifier = Modifier.padding(contentPadding),
                actions = listOf(
                    EmptyScreenAction(MR.strings.action_retry, Icons.Outlined.Refresh, screenModel::loadMore),
                ),
                icon = Icons.Outlined.CloudOff,
                heading = TLMR.strings.source_load_failed,
            )

            state.isLoading -> LoadingScreen(modifier = Modifier.padding(contentPadding))

            else -> EmptyScreen(
                stringRes = MR.strings.no_results_found,
                modifier = Modifier.padding(contentPadding),
            )
        }
    }
}

@Composable
private fun GenreGrid(
    state: GenreScreenModel.State,
    media: HistoryMedia,
    contentPadding: PaddingValues,
    onLoadMore: () -> Unit,
    onOpen: (AniListMedia) -> Unit,
) {
    val gridState = rememberLazyGridState()
    val isNearEnd by remember {
        derivedStateOf {
            val layout = gridState.layoutInfo
            val lastVisible = layout.visibleItemsInfo.lastOrNull()?.index ?: 0
            lastVisible >= layout.totalItemsCount - LOAD_AHEAD
        }
    }
    // After a failure only the button tries again
    LaunchedEffect(isNearEnd, state.items.size) {
        if (isNearEnd && !state.hasFailed) onLoadMore()
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 104.dp),
        state = gridState,
        contentPadding = contentPadding + PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        items(items = state.items, key = { it.id }) { item ->
            val libraryId = state.libraryIds[item.id]
            val coverTitle = libraryId?.let { libraryCoverTitle(media, it) } ?: aniListCoverTitle(item.id)
            PosterCard(
                place = GENRE_PLACE,
                poster = item.toPoster { onOpen(item) }.copy(coverTitle = coverTitle),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (state.isLoading || state.hasFailed) {
            item(key = "more", span = { GridItemSpan(maxLineSpan) }) {
                Box(modifier = Modifier.padding(16.dp), contentAlignment = Alignment.Center) {
                    if (state.isLoading) {
                        CircularProgressIndicator()
                    } else {
                        FilledTonalButton(onClick = onLoadMore) {
                            Text(text = stringResource(MR.strings.action_retry))
                        }
                    }
                }
            }
        }
    }
}

private const val GENRE_PLACE = "genre"

/** How many titles before the end the next ones are loaded. */
private const val LOAD_AHEAD = 9
