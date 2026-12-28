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
import eu.kanade.presentation.util.formatEpisodeNumber
import kotlinx.collections.immutable.ImmutableList
import mihon.feature.migration.list.components.MigrationButtons
import mihon.feature.migration.list.components.MigrationCard
import mihon.feature.migration.list.components.MigrationMatch
import mihon.feature.migration.list.components.MigrationSide
import mihon.feature.migration.list.models.MigratingAnime
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.components.FastScrollLazyColumn
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.components.material.topSmallPaddingValues
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.plus

@Composable
fun AnimeMigrationListScreenContent(
    items: ImmutableList<MigratingAnime>,
    migrationComplete: Boolean,
    finishedCount: Int,
    onItemClick: (Anime) -> Unit,
    onSearchManually: (MigratingAnime) -> Unit,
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
                key = { it.anime.id },
            ) { item ->
                val result by item.searchResult.collectAsState()
                MigrationCard(
                    modifier = Modifier.animateItem(),
                    from = MigrationSide(
                        cover = item.anime,
                        title = item.anime.title,
                        source = item.source,
                        itemCount = item.episodeCount,
                        latestItem = item.latestEpisode?.let(::formatEpisodeNumber),
                        onClick = { onItemClick(item.anime) },
                    ),
                    match = result.toMatch(onItemClick),
                    itemCountText = AYMR.plurals.anime_num_episodes,
                    onSearchManually = { onSearchManually(item) },
                    onSkip = { onSkip(item.anime.id) },
                    onMigrate = { onMigrate(item.anime.id) },
                    onCopy = { onCopy(item.anime.id) },
                )
            }
        }
    }
}

private fun MigratingAnime.SearchResult.toMatch(onItemClick: (Anime) -> Unit): MigrationMatch = when (this) {
    MigratingAnime.SearchResult.Searching -> MigrationMatch.Searching

    MigratingAnime.SearchResult.NotFound -> MigrationMatch.NotFound

    is MigratingAnime.SearchResult.Success -> MigrationMatch.Found(
        MigrationSide(
            cover = anime,
            title = anime.title,
            source = source,
            itemCount = episodeCount,
            latestItem = latestEpisode?.let(::formatEpisodeNumber),
            onClick = { onItemClick(anime) },
        ),
    )
}
