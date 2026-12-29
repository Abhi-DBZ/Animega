package eu.kanade.presentation.download.library.catalog

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.more.settings.widget.groupedRowShape
import eu.kanade.tachiyomi.ui.download.library.domain.DownloadSort
import eu.kanade.tachiyomi.ui.download.library.domain.downloadedTitleColumns
import eu.kanade.tachiyomi.ui.download.library.domain.filterAndSortTitles
import eu.kanade.tachiyomi.ui.download.library.domain.occupiedBytes
import eu.kanade.tachiyomi.ui.download.library.domain.sourcesOf
import eu.kanade.tachiyomi.ui.download.library.model.DownloadCatalog
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedTitle
import java.text.Collator

@Composable
internal fun DownloadedTitlesGrid(
    catalog: DownloadCatalog,
    gridState: LazyGridState,
    bottomPadding: Dp,
    anime: Boolean,
    search: String,
    onResetSearch: () -> Unit,
    showAsList: Boolean,
    onShowAsList: (Boolean) -> Unit,
    onOpenLibrary: () -> Unit,
    onTitle: (Long) -> Unit,
    selected: Set<Long>,
    onToggle: (Long) -> Unit,
    onCatalog: (List<DownloadedTitle>, List<Long>) -> Unit,
    downloading: @Composable (Modifier) -> Unit,
) {
    var membership by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var source by rememberSaveable { mutableStateOf<Long?>(null) }
    var sort by rememberSaveable { mutableStateOf(DownloadSort.Title) }
    var showStorage by rememberSaveable { mutableStateOf(false) }

    val titles = catalog.titles
    val collator = remember { Collator.getInstance() }
    val sources = remember(titles) { sourcesOf(titles, collator) }
    val selectedSource = sources.firstOrNull { it.sourceId == source }
    val filtered = remember(titles, membership, selectedSource?.sourceId, sort, search) {
        filterAndSortTitles(titles, membership, selectedSource?.sourceId, sort, search, collator)
    }
    val visibleIds = remember(filtered) { filtered.map { it.id } }
    SideEffect { onCatalog(titles, visibleIds) }
    val open = { id: Long -> if (selected.isEmpty()) onTitle(id) else onToggle(id) }
    val filteredView = search.isNotBlank() || membership != null || selectedSource != null
    val clearFilters = {
        membership = null
        source = null
        sort = DownloadSort.Title
        onResetSearch()
    }
    val occupied = remember(titles) { occupiedBytes(titles) }

    LazyVerticalGrid(
        columns = DownloadedTitleCells,
        state = gridState,
        // The cards of a row are kept apart by their own padding, so that a row of the list can have none
        contentPadding = PaddingValues(
            start = 16.dp - CardGap,
            top = 4.dp,
            end = 16.dp - CardGap,
            bottom = bottomPadding + 12.dp,
        ),
        modifier = Modifier.fillMaxSize(),
    ) {
        if (search.isBlank()) {
            item(key = "storage", span = { GridItemSpan(maxLineSpan) }) {
                DownloadStorageCard(
                    occupied = occupied,
                    measuring = catalog.measuring,
                    volume = catalog.volume,
                    onDetails = { showStorage = true },
                    modifier = Modifier.padding(horizontal = CardGap, vertical = 4.dp),
                )
            }
            item(key = "downloading", span = { GridItemSpan(maxLineSpan) }) {
                downloading(Modifier.padding(horizontal = CardGap))
            }
        }
        if (titles.isNotEmpty()) {
            item(key = "filters", span = { GridItemSpan(maxLineSpan) }) {
                DownloadedTitlesHeader(
                    shownCount = filtered.size,
                    titleCount = titles.size,
                    filtered = filteredView,
                    showAsList = showAsList,
                    membership = membership,
                    sources = sources,
                    selectedSource = selectedSource,
                    sort = sort,
                    onShowAsList = onShowAsList,
                    onMembership = { membership = it },
                    onSource = { source = it },
                    onSort = { sort = it },
                    onReset = clearFilters.takeIf { filteredView || sort != DownloadSort.Title },
                    modifier = Modifier.padding(start = CardGap + 4.dp, top = 8.dp, bottom = 4.dp),
                )
            }
        }
        if (filtered.isEmpty()) {
            item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                DownloadedTitlesEmpty(noDownloads = titles.isEmpty(), onOpenLibrary = onOpenLibrary)
            }
        }
        itemsIndexed(
            items = filtered,
            key = { _, title -> title.id },
            span = { _, _ -> GridItemSpan(if (showAsList) maxLineSpan else 1) },
            contentType = { _, _ -> if (showAsList) "row" else "cover" },
        ) { index, title ->
            if (showAsList) {
                DownloadedTitleRow(
                    title = title,
                    anime = anime,
                    selected = title.id in selected,
                    shape = groupedRowShape(isFirst = index == 0, isLast = index == filtered.lastIndex),
                    onClick = { open(title.id) },
                    onLongClick = { onToggle(title.id) },
                    modifier = Modifier.padding(horizontal = CardGap, vertical = 1.dp),
                )
            } else {
                DownloadedTitleCard(
                    title = title,
                    anime = anime,
                    selected = title.id in selected,
                    onClick = { open(title.id) },
                    onLongClick = { onToggle(title.id) },
                    modifier = Modifier.padding(horizontal = CardGap, vertical = 4.dp),
                )
            }
        }
    }

    if (showStorage) {
        DownloadStorageSheet(
            anime = anime,
            catalog = catalog,
            occupied = occupied,
            onTitle = {
                showStorage = false
                onTitle(it)
            },
            onDismiss = { showStorage = false },
        )
    }
}

/** Half the space between two covers. */
private val CardGap = 4.dp

private object DownloadedTitleCells : GridCells {
    override fun Density.calculateCrossAxisCellSizes(availableSize: Int, spacing: Int): List<Int> {
        val count = downloadedTitleColumns(availableSize, 110.dp.roundToPx(), spacing)
        return with(GridCells.Fixed(count)) { calculateCrossAxisCellSizes(availableSize, spacing) }
    }
}
