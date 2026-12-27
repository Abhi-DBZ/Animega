package eu.kanade.tachiyomi.ui.browse.manga.migration.sources

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.browse.manga.MigrateMangaSourceScreen
import eu.kanade.presentation.components.MediaIcons
import eu.kanade.presentation.components.TabContent
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.MigrateMangaRoute
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.pluralStringResource

@Composable
fun migrateMangaSourceTab(): TabContent {
    val navigator = LocalNavigator.current
    val viewModel = metroViewModel<MigrateMangaSourceViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val titleCount = state.items.sumOf { (_, count) -> count }.toInt()

    return TabContent(
        titleRes = AYMR.strings.label_migration_manga,
        icon = MediaIcons.Manga,
        summary = if (state.isLoading) {
            ""
        } else {
            pluralStringResource(TLMR.plurals.downloads_title_count, titleCount, titleCount)
        },
        content = { contentPadding, _ ->
            MigrateMangaSourceScreen(
                state = state,
                contentPadding = contentPadding,
                onClickItem = { source ->
                    navigator.push(MigrateMangaRoute(source.id))
                },
                onSort = viewModel::sort,
            )
        },
    )
}
