package eu.kanade.tachiyomi.ui.download.library

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.components.AppBarTitle
import eu.kanade.presentation.components.AppSnackbarHost
import eu.kanade.presentation.components.MediaCard
import eu.kanade.presentation.components.MediaCardTabs
import eu.kanade.presentation.components.MediaIcons
import eu.kanade.presentation.components.SearchToolbar
import eu.kanade.presentation.components.aboveKeyboard
import eu.kanade.presentation.download.library.catalog.DeleteDownloadedTitlesDialog
import eu.kanade.presentation.download.library.catalog.DownloadedTitlesGrid
import eu.kanade.presentation.download.library.catalog.DownloadedTitlesOverflowMenu
import eu.kanade.presentation.download.library.components.DownloadSelectionToolbar
import eu.kanade.presentation.download.library.components.DownloadsCastMiniPlayer
import eu.kanade.presentation.download.library.components.DownloadsLoadError
import eu.kanade.presentation.download.library.components.downloadTitleCountText
import eu.kanade.presentation.download.library.components.downloadedItemTexts
import eu.kanade.tachiyomi.ui.download.library.model.DownloadCatalog
import eu.kanade.tachiyomi.ui.download.library.model.DownloadsState
import eu.kanade.tachiyomi.ui.download.openLibraryAction
import mihon.app.di.appGraph
import mihon.core.navigation.DownloadQueueRoute
import mihon.core.navigation.DownloadedTitleRoute
import mihon.core.navigation.LocalNavigator
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.LoadingScreen
import tachiyomi.presentation.core.util.collectAsState

@Composable
fun DownloadedTitlesScreen(initialAnime: Boolean) {
    val viewModel = metroViewModel<DownloadedTitlesViewModel>()
    val navigator = LocalNavigator.current
    val controller = rememberDownloadedTitlesController(viewModel, initialAnime)
    val anime = controller.anime
    val tabState = rememberSaveableStateHolder()
    val context = LocalContext.current
    val uiPreferences = remember { context.appGraph.uiPreferences }
    val showAsList by uiPreferences.showDownloadsAsList.collectAsState()

    tabState.SaveableStateProvider(anime) {
        val state by viewModel.titles(anime).collectAsStateWithLifecycle()
        val otherState by viewModel.titles(!anime).collectAsStateWithLifecycle()
        val gridState = rememberLazyGridState()
        var isDownloadingShown by remember { mutableStateOf(false) }
        // The list starts at its top again, as the cards above it go away and come back
        val changeQuery = { query: String? ->
            if ((controller.query == null) != (query == null)) gridState.requestScrollToItem(0)
            controller.changeQuery(query)
        }
        BackHandler(enabled = controller.query != null && !controller.selecting) { changeQuery(null) }
        val openQueue = { navigator.push(DownloadQueueRoute) }
        val openTitle = { id: Long -> navigator.push(DownloadedTitleRoute(anime, id)) }

        Scaffold(
            snackbarHost = { AppSnackbarHost(controller.batch.snackbar) },
            bottomBar = {
                controller.batch.castMiniPlayer?.takeUnless {
                    controller.selecting
                }?.let { DownloadsCastMiniPlayer(it) }
            },
            topBar = {
                if (controller.selecting) {
                    DownloadSelectionToolbar(
                        count = controller.selected.size,
                        busy = controller.batch.busy,
                        onClear = controller::clearSelection,
                        onSelectAll = controller.selectMissing,
                        onDelete = controller::requestDeleteSelected,
                        onCast = if (anime && controller.batch.castEnabled) controller::castSelection else null,
                        onPlayback = if (anime) controller::playSelection else null,
                        onFinished = controller::finishSelection,
                        texts = downloadedItemTexts(anime),
                    )
                } else {
                    SearchToolbar(
                        searchQuery = controller.query,
                        onChangeSearchQuery = changeQuery,
                        titleContent = { AppBarTitle(stringResource(TLMR.strings.downloads_library_title)) },
                        navigateUp = navigator::pop,
                        actions = {
                            DownloadedTitlesOverflowMenu(
                                queued = controller.queued,
                                onOpenQueue = openQueue.takeUnless { isDownloadingShown },
                                castConnected = controller.batch.castConnected,
                                onCast = controller.batch::openCast,
                                refreshEnabled = controller.canRefresh,
                                selectAllEnabled = controller.canSelectAll,
                                deleteAllEnabled = controller.canDeleteAll,
                                onRefresh = controller::refresh,
                                onSelectAll = controller::selectAllVisible,
                                onDeleteAll = controller::requestDeleteAll,
                            )
                        },
                    )
                }
            },
        ) { padding ->
            // The covers reach under the navigation bar
            val topPadding = PaddingValues(top = padding.calculateTopPadding())
            val bottomPadding = padding.aboveKeyboard().calculateBottomPadding()
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(topPadding)
                    .consumeWindowInsets(topPadding)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
            ) {
                MediaCardTabs(
                    cards = listOf(
                        MediaCard(
                            icon = MediaIcons.Anime,
                            label = stringResource(AYMR.strings.label_anime),
                            summary = titleCountText(if (anime) state else otherState),
                        ),
                        MediaCard(
                            icon = MediaIcons.Manga,
                            label = stringResource(AYMR.strings.label_manga),
                            summary = titleCountText(if (anime) otherState else state),
                        ),
                    ),
                    selectedIndex = if (anime) 0 else 1,
                    onSelect = { controller.selectMedia(anime = it == 0) },
                    enabled = controller.tabsEnabled,
                )
                if (controller.loadingIndicator) LinearProgressIndicator(Modifier.fillMaxWidth())
                when (val result = state) {
                    DownloadsState.Loading -> LoadingScreen()

                    DownloadsState.Failed -> DownloadsLoadError(viewModel::retry)

                    is DownloadsState.Ready -> DownloadedTitlesGrid(
                        catalog = result.data,
                        gridState = gridState,
                        bottomPadding = bottomPadding,
                        anime = anime,
                        search = controller.query.orEmpty(),
                        onResetSearch = { changeQuery(null) },
                        showAsList = showAsList,
                        onShowAsList = { uiPreferences.showDownloadsAsList.set(it) },
                        onOpenLibrary = openLibraryAction(isAnime = anime),
                        onTitle = openTitle,
                        selected = controller.selected,
                        onToggle = controller::toggle,
                        onCatalog = controller::onCatalog,
                        downloading = { modifier ->
                            DownloadingNow(
                                anime = anime,
                                viewModel = viewModel,
                                onOpenQueue = openQueue,
                                onShownChange = { isDownloadingShown = it },
                                modifier = modifier,
                            )
                        },
                    )
                }
            }
        }
    }
    if (controller.deleteTargets.isNotEmpty()) {
        DeleteDownloadedTitlesDialog(
            targets = controller.deleteTargets,
            deletingAll = controller.deletingAll,
            anime = anime,
            onDismiss = controller::dismissDelete,
            onDelete = controller::confirmDelete,
        )
    }
}

/** Empty until the titles are known. */
@Composable
private fun titleCountText(state: DownloadsState<DownloadCatalog>): String {
    return if (state is DownloadsState.Ready) downloadTitleCountText(state.data.titles.size) else ""
}
