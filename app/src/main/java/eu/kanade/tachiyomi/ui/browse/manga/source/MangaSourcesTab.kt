package eu.kanade.tachiyomi.ui.browse.manga.source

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
import eu.kanade.presentation.browse.manga.MangaSourceOptionsDialog
import eu.kanade.presentation.browse.manga.MangaSourceUiModel
import eu.kanade.presentation.browse.manga.MangaSourcesScreen
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.MediaIcons
import eu.kanade.presentation.components.TabContent
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import mihon.app.di.appGraph
import mihon.core.navigation.BrowseMangaSourceRoute
import mihon.core.navigation.DownloadedTitlesRoute
import mihon.core.navigation.ExtensionsRoute
import mihon.core.navigation.GlobalMangaSearchRoute
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.MangaSourcesFilterRoute
import mihon.core.navigation.MigrationSourcesRoute
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

@Composable
fun mangaSourcesTab(): TabContent {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val viewModel = metroViewModel<MangaSourcesViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()

    val updatesCount = remember { context.appGraph.sourcePreferences.extensionUpdatesCount }
    val extensionUpdates by updatesCount.collectAsState()
    val links = SourceListLinks(
        extensionUpdates = extensionUpdates,
        onClickDownloads = { navigator.push(DownloadedTitlesRoute(anime = false)) },
        onClickExtensions = { navigator.push(ExtensionsRoute(anime = false)) },
        onClickMigrate = { navigator.push(MigrationSourcesRoute(anime = false)) },
    )

    val sourceCount = remember(state.items) {
        // The one used last is in the list a second time at its usual place
        state.items.count { it is MangaSourceUiModel.Item && !it.source.isUsedLast }
    }

    return TabContent(
        titleRes = AYMR.strings.label_manga,
        icon = MediaIcons.Manga,
        summary = if (state.isLoading) {
            ""
        } else {
            pluralStringResource(TLMR.plurals.browse_source_count, sourceCount, sourceCount)
        },
        actions = listOf(
            AppBar.Action(
                title = stringResource(TLMR.strings.browse_search_sources),
                icon = Icons.Outlined.Search,
                onClick = { navigator.push(GlobalMangaSearchRoute()) },
            ),
            AppBar.OverflowAction(
                title = stringResource(TLMR.strings.browse_choose_sources),
                onClick = { navigator.push(MangaSourcesFilterRoute) },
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
            MangaSourcesScreen(
                state = state,
                links = links,
                contentPadding = contentPadding,
                onClickItem = { source, listing ->
                    navigator.push(BrowseMangaSourceRoute(source.id, listing.query))
                },
                onClickPin = viewModel::togglePin,
                onLongClickItem = viewModel::showSourceDialog,
            )

            state.dialog?.let { dialog ->
                val source = dialog.source
                MangaSourceOptionsDialog(
                    source = source,
                    onClickPin = {
                        viewModel.togglePin(source)
                        viewModel.closeDialog()
                    },
                    onClickDisable = {
                        viewModel.toggleSource(source)
                        viewModel.closeDialog()
                    },
                    onClickToggleDataSaver = {
                        viewModel.toggleExcludeFromMangaDataSaver(source)
                        viewModel.closeDialog()
                    }.takeIf { state.dataSaverEnabled },
                    onDismiss = viewModel::closeDialog,
                )
            }

            val internalErrString = stringResource(MR.strings.internal_error)
            LaunchedEffect(Unit) {
                viewModel.events.collectLatest { event ->
                    when (event) {
                        MangaSourcesViewModel.Event.FailedFetchingSources -> {
                            launch { snackbarHostState.showSnackbar(internalErrString) }
                        }
                    }
                }
            }
        },
    )
}
