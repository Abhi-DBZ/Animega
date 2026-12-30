package eu.kanade.presentation.browse.manga

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import eu.kanade.presentation.browse.SourceEntry
import eu.kanade.presentation.browse.SourceList
import eu.kanade.presentation.browse.SourceListLinks
import eu.kanade.presentation.browse.SourceOptionsSheet
import eu.kanade.presentation.browse.manga.components.MangaSourceIcon
import eu.kanade.tachiyomi.ui.browse.manga.source.MangaSourcesViewModel
import eu.kanade.tachiyomi.ui.browse.manga.source.browse.BrowseMangaSourceViewModel.Listing
import eu.kanade.tachiyomi.util.system.LocaleHelper
import tachiyomi.domain.source.manga.model.Pin
import tachiyomi.domain.source.manga.model.Source
import tachiyomi.presentation.core.screens.LoadingScreen
import tachiyomi.source.local.entries.manga.LocalMangaSource

@Composable
fun MangaSourcesScreen(
    state: MangaSourcesViewModel.State,
    links: SourceListLinks,
    contentPadding: PaddingValues,
    onClickItem: (Source, Listing) -> Unit,
    onClickPin: (Source) -> Unit,
    onLongClickItem: (Source) -> Unit,
) {
    if (state.isLoading) {
        LoadingScreen(Modifier.padding(contentPadding))
        return
    }
    val context = LocalContext.current
    val sources = remember(state.items) {
        state.items
            .filterIsInstance<MangaSourceUiModel.Item>()
            .map { it.source }
            // It's in the list a second time at its usual place
            .filterNot { it.isUsedLast }
            .map { source ->
                SourceEntry(
                    key = source.key(),
                    name = source.name,
                    language = LocaleHelper.getSourceDisplayName(source.lang, context),
                    isPinned = Pin.Pinned in source.pin,
                    icon = { modifier -> MangaSourceIcon(source = source, modifier = modifier) },
                    onClick = { onClickItem(source, Listing.Popular) },
                    onLongClick = { onLongClickItem(source) },
                    onClickLatest = { onClickItem(source, Listing.Latest) }.takeIf { source.supportsLatest },
                    onClickPin = { onClickPin(source) },
                )
            }
    }
    SourceList(sources = sources, links = links, contentPadding = contentPadding)
}

@Composable
fun MangaSourceOptionsSheet(
    source: Source,
    onClickPin: () -> Unit,
    onClickDisable: () -> Unit,
    onDismiss: () -> Unit,
) {
    SourceOptionsSheet(
        name = source.name,
        language = LocaleHelper.getSourceDisplayName(source.lang, LocalContext.current),
        isPinned = Pin.Pinned in source.pin,
        onClickPin = onClickPin,
        onClickDisable = onClickDisable.takeIf { source.id != LocalMangaSource.ID },
        onDismiss = onDismiss,
        icon = { MangaSourceIcon(source = source) },
    )
}

sealed interface MangaSourceUiModel {
    data object Downloads : MangaSourceUiModel
    data class Item(val source: Source) : MangaSourceUiModel
    data class Header(val language: String) : MangaSourceUiModel
}
