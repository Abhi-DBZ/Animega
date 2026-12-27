package eu.kanade.tachiyomi.ui.browse.anime.migration.sources

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.browse.anime.MigrateAnimeSourceScreen
import eu.kanade.presentation.components.TabContent
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.MigrateAnimeRoute
import tachiyomi.i18n.aniyomi.AYMR

@Composable
fun migrateAnimeSourceTab(): TabContent {
    val navigator = LocalNavigator.current
    val viewModel = metroViewModel<MigrateAnimeSourceViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()

    return TabContent(
        titleRes = AYMR.strings.label_migration_anime,
        content = { contentPadding, _ ->
            MigrateAnimeSourceScreen(
                state = state,
                contentPadding = contentPadding,
                onClickItem = { source ->
                    navigator.push(MigrateAnimeRoute(source.id))
                },
                onToggleSortingDirection = viewModel::toggleSortingDirection,
                onToggleSortingMode = viewModel::toggleSortingMode,
            )
        },
    )
}
