package eu.kanade.presentation.browse.anime

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.browse.SourceEntry
import eu.kanade.presentation.browse.SourceList
import eu.kanade.presentation.browse.SourceListLinks
import eu.kanade.presentation.browse.anime.components.AnimeSourceIcon
import eu.kanade.tachiyomi.ui.browse.anime.source.AnimeSourcesViewModel
import eu.kanade.tachiyomi.ui.browse.anime.source.browse.BrowseAnimeSourceViewModel.Listing
import eu.kanade.tachiyomi.util.system.LocaleHelper
import kotlinx.collections.immutable.ImmutableList
import tachiyomi.domain.source.anime.model.AnimeSource
import tachiyomi.domain.source.anime.model.Pin
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.LabeledCheckbox
import tachiyomi.presentation.core.components.TextButton
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.LoadingScreen
import tachiyomi.source.local.entries.anime.LocalAnimeSource

@Composable
fun AnimeSourcesScreen(
    state: AnimeSourcesViewModel.State,
    links: SourceListLinks,
    contentPadding: PaddingValues,
    onClickItem: (AnimeSource, Listing) -> Unit,
    onClickPin: (AnimeSource) -> Unit,
    onLongClickItem: (AnimeSource) -> Unit,
) {
    if (state.isLoading) {
        LoadingScreen(Modifier.padding(contentPadding))
        return
    }
    val context = LocalContext.current
    val sources = remember(state.items) {
        state.items
            .filterIsInstance<AnimeSourceUiModel.Item>()
            .map { it.source }
            // It's in the list a second time at its usual place
            .filterNot { it.isUsedLast }
            .map { source ->
                SourceEntry(
                    key = source.key(),
                    name = source.name,
                    language = LocaleHelper.getSourceDisplayName(source.lang, context),
                    isPinned = Pin.Pinned in source.pin,
                    icon = { modifier -> AnimeSourceIcon(source = source, modifier = modifier) },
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
fun AnimeSourceOptionsDialog(
    source: AnimeSource,
    onClickPin: () -> Unit,
    onClickDisable: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        title = {
            Text(text = source.visualName)
        },
        text = {
            Column {
                val textId = if (Pin.Pinned in source.pin) MR.strings.action_unpin else MR.strings.action_pin
                Text(
                    text = stringResource(textId),
                    modifier = Modifier
                        .clickable(onClick = onClickPin)
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                )
                if (source.id != LocalAnimeSource.ID) {
                    Text(
                        text = stringResource(MR.strings.action_disable),
                        modifier = Modifier
                            .clickable(onClick = onClickDisable)
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                    )
                }
            }
        },
        onDismissRequest = onDismiss,
        confirmButton = {},
    )
}

sealed interface AnimeSourceUiModel {
    data object Downloads : AnimeSourceUiModel
    data class Item(val source: AnimeSource) : AnimeSourceUiModel
    data class Header(val language: String, val isCategory: Boolean) : AnimeSourceUiModel
}

// SY -->
@Composable
fun SourceCategoriesDialog(
    source: AnimeSource,
    categories: ImmutableList<String>,
    onClickCategories: (List<String>) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val newCategories = remember(source) {
        mutableStateListOf<String>().also { it += source.categories }
    }
    AlertDialog(
        title = {
            Text(text = source.visualName)
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                categories.forEach { category ->
                    LabeledCheckbox(
                        label = category,
                        checked = category in newCategories,
                        onCheckedChange = {
                            if (it) {
                                newCategories += category
                            } else {
                                newCategories -= category
                            }
                        },
                    )
                }
            }
        },
        onDismissRequest = onDismissRequest,
        confirmButton = {
            TextButton(onClick = { onClickCategories(newCategories.toList()) }) {
                Text(text = stringResource(MR.strings.action_ok))
            }
        },
    )
}
// SY <--
