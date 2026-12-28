package eu.kanade.tachiyomi.ui.browse.anime.source.browse

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material3.FabPosition
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.navigation3.runtime.result.ResultEffect
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.core.util.ifAnimeSourcesLoaded
import eu.kanade.presentation.browse.RemoveEntryDialog
import eu.kanade.presentation.browse.SavedSearchCreateDialog
import eu.kanade.presentation.browse.SavedSearchDeleteDialog
import eu.kanade.presentation.browse.anime.BrowseAnimeSourceContent
import eu.kanade.presentation.browse.anime.MissingSourceScreen
import eu.kanade.presentation.browse.anime.components.BrowseAnimeSourceToolbar
import eu.kanade.presentation.browse.components.SourceFilterButton
import eu.kanade.presentation.browse.components.SourceTab
import eu.kanade.presentation.browse.components.SourceTabPager
import eu.kanade.presentation.browse.components.SourceTopBar
import eu.kanade.presentation.browse.components.rememberSourceTabsVisibility
import eu.kanade.presentation.browse.components.rememberWebPageReturn
import eu.kanade.presentation.category.components.ChangeCategoryDialog
import eu.kanade.presentation.components.AppSnackbarHost
import eu.kanade.presentation.entries.anime.DuplicateAnimeDialog
import eu.kanade.tachiyomi.animesource.online.AnimeHttpSource
import eu.kanade.tachiyomi.ui.browse.anime.migration.search.MigrateAnimeDialog
import eu.kanade.tachiyomi.ui.browse.anime.migration.search.MigrateAnimeDialogScreenModel
import eu.kanade.tachiyomi.ui.browse.anime.source.browse.BrowseAnimeSourceViewModel.Listing
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.launch
import mihon.core.navigation.AnimeRoute
import mihon.core.navigation.AnimeSourcePreferencesRoute
import mihon.core.navigation.CategoryRoute
import mihon.core.navigation.LocalAssistUrl
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.MigrateSeasonSelectRoute
import mihon.core.navigation.WebViewRoute
import tachiyomi.core.common.util.lang.launchIO
import tachiyomi.domain.source.anime.model.StubAnimeSource
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.LoadingScreen
import tachiyomi.source.local.entries.anime.LocalAnimeSource

data class BrowseAnimeSearchEvent(
    val query: String,
    val genre: Boolean = false,
)

@Composable
fun BrowseAnimeSourceScreen(
    sourceId: Long,
    listingQuery: String?,
    // SY -->
    filtersJson: String? = null,
    savedSearch: Long? = null,
    // SY <--
) {
    if (!ifAnimeSourcesLoaded()) {
        LoadingScreen()
        return
    }

    val viewModel =
        assistedMetroViewModel<BrowseAnimeSourceViewModel, BrowseAnimeSourceViewModel.Factory> {
            create(
                sourceId = sourceId,
                listingQuery = listingQuery,
                filtersJson = filtersJson,
                savedSearch = savedSearch,
            )
        }
    val state by viewModel.state.collectAsState()

    val navigator = LocalNavigator.current
    val navigateUp: () -> Unit = {
        when {
            !state.isUserQuery && state.toolbarQuery != null -> viewModel.setToolbarQuery(null)
            else -> navigator.pop()
        }
    }

    // SY -->
    val context = LocalContext.current
    // SY <--

    // KMK -->
    viewModel.source.let {
        // KMK <--
        if (it is StubAnimeSource) {
            MissingSourceScreen(
                source = it,
                navigateUp = navigateUp,
            )
            return
        }
    }

    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val uriHandler = LocalUriHandler.current
    val snackbarHostState = remember { SnackbarHostState() }

    val onHelpClick = { uriHandler.openUri(LocalAnimeSource.HELP_URL) }
    val openWebView = f@{ closeWhenCleared: Boolean ->
        val source = viewModel.source as? AnimeHttpSource ?: return@f
        navigator.push(
            WebViewRoute(
                url = source.getHomeUrl(),
                initialTitle = source.name,
                sourceId = source.id,
                closeWhenCleared = closeWhenCleared,
            ),
        )
    }
    var shownList by remember { mutableStateOf<LazyPagingItems<*>?>(null) }
    val onWebPageOpened = rememberWebPageReturn { shownList?.let { if (it.itemCount == 0) it.refresh() } }
    val onWebViewClick = {
        onWebPageOpened()
        openWebView(false)
    }

    var assistUrl by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(viewModel.source) {
        assistUrl = (viewModel.source as? AnimeHttpSource)?.getHomeUrl()
    }
    LocalAssistUrl.current(assistUrl)

    val tabs = sourceTabs(state, supportsLatest = viewModel.source.supportsLatest)
    val selectedTab = tabs.indexOfFirst { it.key == state.listing.tabKey }
    val pagerState = rememberPagerState(initialPage = selectedTab.coerceAtLeast(0)) { tabs.size }
    val onSelectTab = { index: Int ->
        when (index) {
            0 -> viewModel.showListing(Listing.Popular)

            else -> {
                val key = tabs[index].key
                val section = state.homeSections.indices.firstOrNull { sectionTabKey(it) == key }
                val savedSearch = state.savedSearches.firstOrNull { savedSearchTabKey(it.id) == key }
                when {
                    section != null -> viewModel.onHomeSection(section)

                    savedSearch != null -> viewModel.onSavedSearch(savedSearch) {
                        context.toast(it)
                        // It can't be shown, so go back to what is
                        if (selectedTab >= 0) scope.launch { pagerState.animateScrollToPage(selectedTab) }
                    }

                    else -> viewModel.showListing(Listing.Latest)
                }
            }
        }
    }

    var topBarHeight by remember { mutableIntStateOf(0) }
    val tabsVisibility = rememberSourceTabsVisibility(shownList = state.listing)
    Scaffold(
        modifier = Modifier.nestedScroll(tabsVisibility),
        topBar = {
            SourceTopBar(
                title = viewModel.source.name,
                navigateUp = navigateUp,
                searchQuery = state.toolbarQuery,
                onSearchQueryChange = viewModel::setToolbarQuery,
                onSearch = viewModel::search,
                tabs = tabs,
                selectedTab = if (selectedTab >= 0) pagerState.targetPage else -1,
                onSelectTab = onSelectTab,
                areTabsVisible = tabsVisibility.isVisible,
                modifier = Modifier.onSizeChanged { topBarHeight = it.height },
            )
        },
        floatingActionButton = {
            BrowseAnimeSourceToolbar(
                onSearchClick = { viewModel.setToolbarQuery("") }.takeIf { state.toolbarQuery == null },
                source = viewModel.source,
                displayMode = viewModel.displayMode,
                onDisplayModeChange = { viewModel.displayMode = it },
                onWebViewClick = onWebViewClick,
                onHelpClick = onHelpClick,
                onSettingsClick = { navigator.push(AnimeSourcePreferencesRoute(sourceId)) },
                filterButton = {
                    val hasFilters = state.filters.isNotEmpty()
                    if (hasFilters || state.savedSearches.isNotEmpty()) {
                        SourceFilterButton(hasFilters = hasFilters, onClick = viewModel::openFilterSheet)
                    }
                },
            )
        },
        floatingActionButtonPosition = FabPosition.Center,
        snackbarHost = { AppSnackbarHost(hostState = snackbarHostState) },
    ) { paddingValues ->
        val animeTitles = @Composable { listing: Listing, isShown: Boolean ->
            val animeList = remember(listing) { viewModel.pagingFlow(listing) }.collectAsLazyPagingItems()
            if (isShown) SideEffect { shownList = animeList }
            BrowseAnimeSourceContent(
                source = viewModel.source,
                animeList = animeList,
                columns = viewModel.getColumnsPreference(LocalConfiguration.current.orientation),
                entries = viewModel.getColumnsPreferenceForCurrentOrientation(LocalConfiguration.current.orientation),
                topBarHeight = topBarHeight,
                displayMode = viewModel.displayMode,
                snackbarHostState = snackbarHostState,
                contentPadding = paddingValues,
                onWebViewClick = onWebViewClick,
                // A list that is only swiped past has no reason to open the web page
                onCloudflareCheck = { openWebView(true) }.takeIf { isShown },
                onLocalAnimeSourceHelpClick = onHelpClick,
                onAnimeClick = { navigator.push(AnimeRoute(it.id, true)) },
                onAnimeLongClick = { anime ->
                    scope.launchIO {
                        val duplicateAnime = viewModel.getDuplicateAnimelibAnime(anime)
                        when {
                            anime.favorite -> viewModel.requestRemoval(anime)

                            duplicateAnime != null -> viewModel.setDialog(
                                BrowseAnimeSourceViewModel.Dialog.AddDuplicateAnime(
                                    anime,
                                    duplicateAnime,
                                ),
                            )

                            else -> viewModel.addFavorite(anime)
                        }
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                },
            )
        }
        if (selectedTab < 0) {
            animeTitles(state.listing, true)
        } else {
            SourceTabPager(
                state = pagerState,
                tabs = tabs,
                selectedIndex = selectedTab,
                onSwipe = onSelectTab,
            ) { page ->
                // The lists of other tabs are only known once they are opened
                val lastListing = remember { mutableStateOf<Listing?>(null) }
                if (page == selectedTab) SideEffect { lastListing.value = state.listing }
                val listing = when {
                    page == selectedTab -> state.listing
                    tabs[page].key == POPULAR_TAB -> Listing.Popular
                    tabs[page].key == LATEST_TAB -> Listing.Latest
                    else -> lastListing.value
                }
                if (listing == null) {
                    LoadingScreen(modifier = Modifier.padding(paddingValues))
                } else {
                    animeTitles(listing, page == selectedTab)
                }
            }
        }
    }

    val onDismissRequest = { viewModel.setDialog(null) }
    when (val dialog = state.dialog) {
        is BrowseAnimeSourceViewModel.Dialog.Filter -> {
            SourceFilterAnimeDialog(
                onDismissRequest = onDismissRequest,
                filters = state.filters,
                onReset = viewModel::resetFilters,
                onFilter = { viewModel.search(filters = state.filters) },
                onUpdate = viewModel::setFilters,
                // SY -->
                startExpanded = viewModel.startExpanded,
                onSave = viewModel::onSaveSearch,
                savedSearches = state.savedSearches,
                onSavedSearch = { search ->
                    viewModel.onSavedSearch(search) {
                        context.toast(it)
                    }
                },
                onSavedSearchPress = viewModel::onSavedSearchPress,
                // KMK -->
                onSavedSearchPressDesc = stringResource(TLMR.strings.saved_searches_delete),
                // KMK <--
                // SY <--
            )
        }

        is BrowseAnimeSourceViewModel.Dialog.AddDuplicateAnime -> {
            DuplicateAnimeDialog(
                onDismissRequest = onDismissRequest,
                onConfirm = { viewModel.changeAnimeFavorite(dialog.anime) },
                onOpenAnime = { navigator.push(AnimeRoute(dialog.duplicate.id)) },
                onMigrate = {
                    viewModel.setDialog(
                        BrowseAnimeSourceViewModel.Dialog.Migrate(dialog.anime, dialog.duplicate),
                    )
                },
            )
        }

        is BrowseAnimeSourceViewModel.Dialog.Migrate -> {
            MigrateAnimeDialog(
                oldAnime = dialog.oldAnime,
                newAnime = dialog.newAnime,
                screenModel = metroViewModel<MigrateAnimeDialogScreenModel>(),
                onDismissRequest = onDismissRequest,
                onClickTitle = { navigator.push(AnimeRoute(dialog.oldAnime.id)) },
                onClickSeasons = {
                    navigator.push(MigrateSeasonSelectRoute(dialog.oldAnime.id, dialog.newAnime.id))
                },
                onPopScreen = navigator::pop,
            )
        }

        is BrowseAnimeSourceViewModel.Dialog.RemoveAnime -> {
            RemoveEntryDialog(
                onDismissRequest = onDismissRequest,
                onConfirm = { viewModel.changeAnimeFavorite(dialog.anime) },
                entryToRemove = dialog.anime.title,
            )
        }

        is BrowseAnimeSourceViewModel.Dialog.ChangeAnimeCategory -> {
            ChangeCategoryDialog(
                initialSelection = dialog.initialSelection,
                onDismissRequest = onDismissRequest,
                onEditCategories = { navigator.push(CategoryRoute) },
                onConfirm = { include, _ ->
                    viewModel.changeAnimeFavorite(dialog.anime)
                    viewModel.moveAnimeToCategories(dialog.anime, include)
                },
            )
        }

        is BrowseAnimeSourceViewModel.Dialog.CreateSavedSearch -> SavedSearchCreateDialog(
            onDismissRequest = onDismissRequest,
            currentSavedSearches = state.savedSearches.map { it.name }.toImmutableList(),
            saveSearch = viewModel::saveSearch,
        )

        is BrowseAnimeSourceViewModel.Dialog.DeleteSavedSearch -> SavedSearchDeleteDialog(
            onDismissRequest = onDismissRequest,
            name = dialog.name,
            deleteSavedSearch = { viewModel.deleteSearch(dialog.idToDelete) },
        )

        else -> {}
    }

    ResultEffect<BrowseAnimeSearchEvent> {
        if (it.genre) {
            viewModel.searchGenre(it.query)
        } else {
            viewModel.search(it.query)
        }
    }
}

/** The lists of the source: popular and latest titles, its own sections, and the searches saved for it. */
@Composable
private fun sourceTabs(state: BrowseAnimeSourceViewModel.State, supportsLatest: Boolean): List<SourceTab> {
    val popular = stringResource(MR.strings.popular)
    val latest = stringResource(MR.strings.latest)
    return remember(state.homeSections, state.savedSearches, supportsLatest, popular, latest) {
        buildList {
            add(SourceTab(POPULAR_TAB, popular, Icons.Outlined.Favorite))
            if (supportsLatest) add(SourceTab(LATEST_TAB, latest, Icons.Outlined.NewReleases))
            state.homeSections.forEachIndexed { index, name -> add(SourceTab(sectionTabKey(index), name)) }
            state.savedSearches.forEach { add(SourceTab(savedSearchTabKey(it.id), it.name)) }
        }
    }
}

/** Which tab shows this listing, null for the results of a search. */
private val Listing.tabKey: String?
    get() = when (this) {
        Listing.Popular -> POPULAR_TAB
        Listing.Latest -> LATEST_TAB
        is Listing.Search -> homeSection?.let(::sectionTabKey) ?: savedSearchId?.let(::savedSearchTabKey)
    }

private fun sectionTabKey(index: Int) = "section-$index"

private fun savedSearchTabKey(id: Long) = "saved-$id"

private const val POPULAR_TAB = "popular"
private const val LATEST_TAB = "latest"
