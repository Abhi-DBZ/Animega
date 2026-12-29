package eu.kanade.presentation.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FabPosition
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.StringResource
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.domain.history.HistoryMedia
import eu.kanade.presentation.components.FloatingSearchBar
import eu.kanade.presentation.components.StatusBarBackground
import eu.kanade.presentation.components.aniListCoverTitle
import eu.kanade.presentation.components.coverDeparture
import eu.kanade.presentation.components.departingCover
import eu.kanade.presentation.components.libraryCoverTitle
import eu.kanade.presentation.entries.components.ItemCover
import eu.kanade.tachiyomi.ui.home.TitleSearchScreenModel
import eu.kanade.tachiyomi.ui.home.TitleSearchScreenModel.Result
import eu.kanade.tachiyomi.ui.home.TitleSearchScreenModel.State
import mihon.core.navigation.AnimeRoute
import mihon.core.navigation.GlobalAnimeSearchRoute
import mihon.core.navigation.GlobalMangaSearchRoute
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.MangaRoute
import mihon.core.navigation.TitleInfoRoute
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.LoadingScreen
import tachiyomi.presentation.core.theme.accent

/** Finds anime and manga on AniList. A result opens from the library, or else gets a page about it. */
@Composable
fun TitleSearchScreen() {
    val screenModel = metroViewModel<TitleSearchScreenModel>()
    val navigator = LocalNavigator.current
    val query by screenModel.query.collectAsState()
    val state by screenModel.state.collectAsState()
    var shownMedia by rememberSaveable { mutableStateOf<HistoryMedia?>(null) }

    fun searchExtensions(media: HistoryMedia, text: String) {
        navigator.push(
            when (media) {
                HistoryMedia.Anime -> GlobalAnimeSearchRoute(text)
                HistoryMedia.Manga -> GlobalMangaSearchRoute(text)
            },
        )
    }

    fun open(result: Result) {
        val id = result.libraryId
        when {
            id == null -> navigator.push(TitleInfoRoute(result.item.id, anime = result.media == HistoryMedia.Anime))
            result.media == HistoryMedia.Anime -> navigator.push(AnimeRoute(id))
            else -> navigator.push(MangaRoute(id))
        }
    }

    Scaffold(
        topBar = { StatusBarBackground() },
        floatingActionButton = {
            FloatingSearchBar(
                searchQuery = query,
                onSearchQueryChange = { screenModel.setQuery(it.orEmpty()) },
                onClose = navigator::pop,
                placeholder = stringResource(TLMR.strings.title_search_hint),
            )
        },
        floatingActionButtonPosition = FabPosition.Center,
    ) { contentPadding ->
        val current = state
        if (current == State.Loading) {
            LoadingScreen(modifier = Modifier.padding(contentPadding))
            return@Scaffold
        }
        LazyColumn(contentPadding = contentPadding) {
            when (current) {
                State.Empty -> item { SearchMessage(TLMR.strings.title_search_intro) }

                State.Failed -> item {
                    SearchMessage(TLMR.strings.title_search_failed) {
                        Button(onClick = screenModel::retry) { Text(text = stringResource(MR.strings.action_retry)) }
                    }
                }

                is State.Found -> {
                    item(key = "filter") { MediaFilter(selected = shownMedia, onSelect = { shownMedia = it }) }
                    val shown = current.results.filter { shownMedia == null || it.media == shownMedia }
                    if (shown.isEmpty()) item { SearchMessage(MR.strings.no_results_found) }
                    HistoryMedia.entries.forEach { media ->
                        val results = shown.filter { it.media == media }
                        resultSection(
                            media = media,
                            results = if (shownMedia == null) results.take(FEW_RESULTS) else results,
                            onShowAll = { shownMedia = media }
                                .takeIf { shownMedia == null && results.size > FEW_RESULTS },
                            onClick = ::open,
                        )
                    }
                }

                State.Loading -> Unit
            }
            if (current != State.Empty) {
                item(key = "extensions") {
                    ExtensionSearch(query = query.trim(), onClick = { searchExtensions(it, query.trim()) })
                }
            }
        }
    }
}

private fun LazyListScope.resultSection(
    media: HistoryMedia,
    results: List<Result>,
    onShowAll: (() -> Unit)?,
    onClick: (Result) -> Unit,
) {
    if (results.isEmpty()) return
    item(key = media.name) { HomeSectionHeader(title = stringResource(media.titleRes), onClick = onShowAll) }
    items(items = results, key = { "${it.media}_${it.item.id}" }) { result ->
        ResultRow(result = result, onClick = { onClick(result) })
    }
}

@Composable
private fun MediaFilter(selected: HistoryMedia?, onSelect: (HistoryMedia?) -> Unit) {
    Row(
        modifier = Modifier.padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        listOf(null, HistoryMedia.Anime, HistoryMedia.Manga).forEach { media ->
            FilterChip(
                selected = media == selected,
                onClick = { onSelect(media) },
                label = { Text(text = stringResource(media?.titleRes ?: MR.strings.all)) },
            )
        }
    }
}

@Composable
private fun ResultRow(result: Result, onClick: () -> Unit) {
    val item = result.item
    val coverTitle = result.libraryId?.let { libraryCoverTitle(result.media, it) } ?: aniListCoverTitle(item.id)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .coverDeparture(SEARCH_PLACE, coverTitle, item.coverUrl)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ItemCover.Book(
            data = item.coverUrl,
            modifier = Modifier
                .departingCover(SEARCH_PLACE, coverTitle)
                .width(56.dp),
            shape = RoundedCornerShape(12.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = listOfNotNull(
                    item.format?.replace('_', ' '),
                    item.startDate?.year?.toString(),
                    item.averageScore?.let { "★ $it%" },
                ).joinToString(" • "),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (result.libraryId != null) {
                Text(
                    text = stringResource(TLMR.strings.title_search_in_library),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.accent,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

/** For what AniList doesn't know: looks for exactly what was typed. */
@Composable
private fun ExtensionSearch(query: String, onClick: (HistoryMedia) -> Unit) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 24.dp)) {
        Text(
            text = stringResource(TLMR.strings.title_search_extensions, query),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            HistoryMedia.entries.forEach { media ->
                FilledTonalButton(onClick = { onClick(media) }, modifier = Modifier.weight(1f)) {
                    Text(text = stringResource(media.titleRes))
                }
            }
        }
    }
}

@Composable
private fun SearchMessage(textRes: StringResource, action: @Composable () -> Unit = {}) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(textRes),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        action()
    }
}

private val HistoryMedia.titleRes: StringResource
    get() = when (this) {
        HistoryMedia.Anime -> AYMR.strings.label_anime
        HistoryMedia.Manga -> AYMR.strings.label_manga
    }

/** How many of each kind show next to the other kind. */
private const val FEW_RESULTS = 6

private const val SEARCH_PLACE = "titleSearch"
