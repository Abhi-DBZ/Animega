package eu.kanade.tachiyomi.ui.browse.anime.source

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.browse.SourceListLinks
import eu.kanade.presentation.browse.anime.AnimeSourceOptionsDialog
import eu.kanade.presentation.browse.anime.AnimeSourceUiModel
import eu.kanade.presentation.browse.anime.AnimeSourcesScreen
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.MediaIcons
import eu.kanade.presentation.components.TabContent
import eu.kanade.tachiyomi.ui.browse.anime.source.browse.BrowseAnimeSourceViewModel
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import mihon.app.di.appGraph
import mihon.core.navigation.AnimeSourcesFilterRoute
import mihon.core.navigation.BrowseAnimeSourceRoute
import mihon.core.navigation.DownloadedTitlesRoute
import mihon.core.navigation.ExtensionsRoute
import mihon.core.navigation.GlobalAnimeSearchRoute
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.MigrationSourcesRoute
import mihon.core.navigation.SourceFeedRoute
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

@Composable
fun animeSourcesTab(): TabContent {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val viewModel = metroViewModel<AnimeSourcesViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()

    val updatesCount = remember { context.appGraph.sourcePreferences.animeExtensionUpdatesCount }
    val extensionUpdates by updatesCount.collectAsState()
    val links = SourceListLinks(
        extensionUpdates = extensionUpdates,
        onClickDownloads = { navigator.push(DownloadedTitlesRoute(anime = true)) },
        onClickExtensions = { navigator.push(ExtensionsRoute(anime = true)) },
        onClickMigrate = { navigator.push(MigrationSourcesRoute(anime = true)) },
    )

    val sourceCount = remember(state.items) {
        // The one used last is in the list a second time at its usual place
        state.items.count { it is AnimeSourceUiModel.Item && !it.source.isUsedLast }
    }

    return TabContent(
        titleRes = AYMR.strings.label_anime,
        icon = MediaIcons.Anime,
        summary = if (state.isLoading) {
            ""
        } else {
            pluralStringResource(TLMR.plurals.browse_source_count, sourceCount, sourceCount)
        },
        actions = persistentListOf(
            AppBar.Action(
                title = stringResource(TLMR.strings.browse_search_sources),
                icon = Icons.Outlined.Search,
                onClick = { navigator.push(GlobalAnimeSearchRoute()) },
            ),
            AppBar.OverflowAction(
                title = stringResource(TLMR.strings.browse_choose_sources),
                onClick = { navigator.push(AnimeSourcesFilterRoute) },
            ),
            AppBar.OverflowAction(
                title = stringResource(MR.strings.label_extensions),
                onClick = links.onClickExtensions,
            ),
            AppBar.OverflowAction(
                title = stringResource(MR.strings.label_migration),
                onClick = links.onClickMigrate,
            ),
        ),
        content = { contentPadding, snackbarHostState ->
            AnimeSourcesScreen(
                state = state,
                links = links,
                contentPadding = contentPadding,
                onClickItem = { source, listing ->
                    // SY -->
                    val route = when {
                        listing == BrowseAnimeSourceViewModel.Listing.Popular &&
                            viewModel.useNewSourceNavigation -> SourceFeedRoute(source.id)

                        else -> BrowseAnimeSourceRoute(source.id, listing.query)
                    }
                    navigator.push(route)
                    // SY <--
                },
                onClickPin = viewModel::togglePin,
                onLongClickItem = viewModel::showSourceDialog,
            )

            state.dialog?.let { dialog ->
                val source = dialog.source
                AnimeSourceOptionsDialog(
                    source = source,
                    onClickPin = {
                        viewModel.togglePin(source)
                        viewModel.closeDialog()
                    },
                    onClickDisable = {
                        viewModel.toggleSource(source)
                        viewModel.closeDialog()
                    },
                    onDismiss = viewModel::closeDialog,
                )
            }

            val internalErrString = stringResource(MR.strings.internal_error)
            LaunchedEffect(Unit) {
                viewModel.events.collectLatest { event ->
                    when (event) {
                        AnimeSourcesViewModel.Event.FailedFetchingSources -> {
                            launch { snackbarHostState.showSnackbar(internalErrString) }
                        }
                    }
                }
            }
        },
    )
}
