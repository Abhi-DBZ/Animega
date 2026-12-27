package eu.kanade.presentation.browse.anime

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import eu.kanade.domain.source.interactor.SetMigrateSorting
import eu.kanade.presentation.browse.MigrateSourceEntry
import eu.kanade.presentation.browse.MigrateSourceList
import eu.kanade.presentation.browse.anime.components.AnimeSourceIcon
import eu.kanade.tachiyomi.ui.browse.anime.migration.sources.MigrateAnimeSourceViewModel
import eu.kanade.tachiyomi.util.system.LocaleHelper
import eu.kanade.tachiyomi.util.system.copyToClipboard
import tachiyomi.domain.source.anime.model.AnimeSource
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.screens.LoadingScreen

@Composable
fun MigrateAnimeSourceScreen(
    state: MigrateAnimeSourceViewModel.State,
    contentPadding: PaddingValues,
    onClickItem: (AnimeSource) -> Unit,
    onSort: (SetMigrateSorting.Mode, SetMigrateSorting.Direction) -> Unit,
) {
    if (state.isLoading) {
        LoadingScreen(Modifier.padding(contentPadding))
        return
    }
    if (state.isEmpty) {
        EmptyScreen(
            stringRes = MR.strings.information_empty_library,
            modifier = Modifier.padding(contentPadding),
        )
        return
    }
    val context = LocalContext.current
    val entries = remember(state.items) {
        state.items.map { (source, count) ->
            val id = source.id.toString()
            MigrateSourceEntry(
                id = source.id,
                name = source.name.ifBlank { id },
                language = if (source.lang.isEmpty()) "" else LocaleHelper.getSourceDisplayName(source.lang, context),
                isMissing = source.isStub,
                titleCount = count.toInt(),
                icon = { modifier -> AnimeSourceIcon(source = source, modifier = modifier) },
                onClick = { onClickItem(source) },
                onLongClick = { context.copyToClipboard(id, id) },
            )
        }
    }
    MigrateSourceList(
        entries = entries,
        sortingMode = state.sortingMode,
        sortingDirection = state.sortingDirection,
        onSort = onSort,
        contentPadding = contentPadding,
    )
}
