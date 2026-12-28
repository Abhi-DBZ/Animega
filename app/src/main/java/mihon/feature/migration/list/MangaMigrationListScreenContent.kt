package mihon.feature.migration.list

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.util.formatChapterNumber
import kotlinx.collections.immutable.ImmutableList
import mihon.feature.migration.list.components.MigrationButtons
import mihon.feature.migration.list.components.MigrationCard
import mihon.feature.migration.list.components.MigrationMatch
import mihon.feature.migration.list.components.MigrationSide
import mihon.feature.migration.list.models.MigratingManga
import tachiyomi.domain.entries.manga.model.Manga
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.FastScrollLazyColumn
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.components.material.topSmallPaddingValues
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.plus

@Composable
fun MangaMigrationListScreenContent(
    items: ImmutableList<MigratingManga>,
    migrationComplete: Boolean,
    finishedCount: Int,
    onItemClick: (Manga) -> Unit,
    onSearchManually: (MigratingManga) -> Unit,
    onSkip: (Long) -> Unit,
    onMigrate: (Long) -> Unit,
    onCopy: (Long) -> Unit,
    openMigrationDialog: (Boolean) -> Unit,
) {
    Scaffold(
        topBar = { scrollBehavior ->
            AppBar(
                title = if (items.isNotEmpty()) {
                    stringResource(MR.strings.migrationListScreenTitleWithProgress, finishedCount, items.size)
                } else {
                    stringResource(MR.strings.migrationListScreenTitle)
                },
                scrollBehavior = scrollBehavior,
            )
        },
        bottomBar = {
            if (items.isNotEmpty()) {
                MigrationButtons(
                    enabled = migrationComplete,
                    onCopy = { openMigrationDialog(true) },
                    onMigrate = { openMigrationDialog(false) },
                )
            }
        },
    ) { contentPadding ->
        FastScrollLazyColumn(
            contentPadding = contentPadding + topSmallPaddingValues,
        ) {
            if (items.isNotEmpty() && finishedCount < items.size) {
                item(key = "progress") {
                    LinearProgressIndicator(
                        progress = { finishedCount.toFloat() / items.size },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }
            items(
                items = items,
                key = { it.manga.id },
            ) { item ->
                val result by item.searchResult.collectAsState()
                MigrationCard(
                    modifier = Modifier.animateItem(),
                    from = MigrationSide(
                        cover = item.manga,
                        title = item.manga.title,
                        source = item.source,
                        itemCount = item.chapterCount,
                        latestItem = item.latestChapter?.let(::formatChapterNumber),
                        onClick = { onItemClick(item.manga) },
                    ),
                    match = result.toMatch(onItemClick),
                    itemCountText = MR.plurals.manga_num_chapters,
                    onSearchManually = { onSearchManually(item) },
                    onSkip = { onSkip(item.manga.id) },
                    onMigrate = { onMigrate(item.manga.id) },
                    onCopy = { onCopy(item.manga.id) },
                )
            }
        }
    }
}

private fun MigratingManga.SearchResult.toMatch(onItemClick: (Manga) -> Unit): MigrationMatch = when (this) {
    MigratingManga.SearchResult.Searching -> MigrationMatch.Searching

    MigratingManga.SearchResult.NotFound -> MigrationMatch.NotFound

    is MigratingManga.SearchResult.Success -> MigrationMatch.Found(
        MigrationSide(
            cover = manga,
            title = manga.title,
            source = source,
            itemCount = chapterCount,
            latestItem = latestChapter?.let(::formatChapterNumber),
            onClick = { onItemClick(manga) },
        ),
    )
}
