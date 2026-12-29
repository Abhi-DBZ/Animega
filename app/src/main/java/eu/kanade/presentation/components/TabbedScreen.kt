package eu.kanade.presentation.components

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.FabPosition
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import dev.icerock.moko.resources.StringResource
import eu.kanade.tachiyomi.ui.browse.feed.FeedScreenModel
import kotlinx.coroutines.launch
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.components.material.TabText
import tachiyomi.presentation.core.i18n.stringResource

/**
 * Toolbar, tab row and a pager of [tabs].
 *
 * @param topBarOpacity when set, the toolbar and tabs are drawn over the pages with this background opacity, and each
 * page gets their height as top padding to reach under them on purpose. Scrolling the pages then slides the toolbar
 * away, and the tabs too on short screens.
 * @param overlayBackground drawn behind the pages in that mode, given the chrome height.
 * @param overlayTabsDrop how far below the toolbar the tabs sit in that mode, so a page can carry them under its
 * header.
 * @param scrollPageToTop sends a page back to its top when its already selected tab is tapped again in that mode;
 * switching to another tab keeps that page where it was.
 * @param pageScrollState the list a vertical drag on the tabs scrolls in that mode, since they sit above the pager.
 */
@Composable
fun TabbedScreen(
    titleRes: StringResource?,
    tabs: List<TabContent>,
    modifier: Modifier = Modifier,
    state: PagerState = rememberPagerState { tabs.size },
    mangaSearchQuery: String? = null,
    onChangeMangaSearchQuery: (String?) -> Unit = {},
    animeSearchQuery: String? = null,
    onChangeAnimeSearchQuery: (String?) -> Unit = {},
    animeExtensionsTabIndex: Int = -1,
    mangaExtensionsTabIndex: Int = -1,
    segmentedTabs: Boolean = false,
    // KMK -->
    feedScreenModel: FeedScreenModel,
    // KMK <--
    userScrollEnabled: Boolean = true,
    topBarOpacity: (() -> Float)? = null,
    overlayBackground: @Composable (chromeHeight: Dp) -> Unit = {},
    overlaySegments: List<MediaSegment> = emptyList(),
    overlayTabsDrop: () -> Float = { 0f },
    scrollPageToTop: suspend (page: Int) -> Unit = {},
    pageScrollState: (page: Int) -> ScrollableState? = { null },
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    // KMK -->
    val feedState by feedScreenModel.state.collectAsState()
    // KMK <--

    val currentPage = state.currentPage.coerceIn(0, tabs.lastIndex)
    val currentTab = tabs[currentPage]
    val searchQuery = when (currentPage) {
        mangaExtensionsTabIndex -> mangaSearchQuery
        animeExtensionsTabIndex -> animeSearchQuery
        else -> null
    }.takeIf { currentTab.searchEnabled }
    val onChangeSearchQuery: (String?) -> Unit = when (currentPage) {
        mangaExtensionsTabIndex -> onChangeMangaSearchQuery
        animeExtensionsTabIndex -> onChangeAnimeSearchQuery
        else -> ({})
    }
    BackHandler(enabled = searchQuery != null) { onChangeSearchQuery(null) }

    val toolbar: @Composable (chromeColors: TabChromeColors?) -> Unit = { chromeColors ->
        if (titleRes != null) {
            AppBar(
                titleContent = {
                    AppBarTitle(
                        stringResource(titleRes),
                        modifier = modifier,
                        currentTab.subtitle,
                        currentTab.numberTitle,
                    )
                },
                actions = { AppBarActions(currentTab.actions) },
                navigateUp = currentTab.navigateUp,
                backgroundColor = chromeColors?.let { Color.Transparent },
                contentColor = chromeColors?.content,
            )
        }
    }
    val pager: @Composable (contentPadding: PaddingValues) -> Unit = { pagePadding ->
        HorizontalPager(
            modifier = Modifier.fillMaxSize(),
            state = state,
            userScrollEnabled = userScrollEnabled,
            verticalAlignment = Alignment.Top,
        ) { page ->
            tabs[page].content(pagePadding, snackbarHostState)
        }
    }

    Scaffold(
        topBar = {
            if (topBarOpacity == null && titleRes != null) {
                SearchAwareTopBar(isSearching = searchQuery != null) { toolbar(null) }
            }
        },
        floatingActionButton = {
            val onClickSearch = currentTab.onClickSearch
            if (currentTab.searchEnabled || onClickSearch != null) {
                FloatingSearchBar(
                    searchQuery = searchQuery,
                    onSearchQueryChange = { if (onClickSearch != null) onClickSearch() else onChangeSearchQuery(it) },
                )
            }
        },
        floatingActionButtonPosition = FabPosition.Center,
        snackbarHost = { AppSnackbarHost(hostState = snackbarHostState) },
    ) { contentPadding ->
        val layoutDirection = LocalLayoutDirection.current
        val sidePadding = Modifier.padding(
            start = contentPadding.calculateStartPadding(layoutDirection),
            end = contentPadding.calculateEndPadding(layoutDirection),
        )
        val bottomPadding = contentPadding.calculateBottomPadding()
        if (topBarOpacity == null) {
            // In landscape the bars leave little room for the list, so the segmented tabs make way while
            // scrolling down.
            val hideTabsOnScroll = segmentedTabs &&
                LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
            val tabsOnScroll = remember { TabsScrollVisibility() }
            Column(
                modifier = sidePadding
                    .padding(top = contentPadding.calculateTopPadding())
                    .then(if (hideTabsOnScroll) Modifier.nestedScroll(tabsOnScroll) else Modifier),
            ) {
                if (segmentedTabs) {
                    AnimatedVisibility(visible = !hideTabsOnScroll || tabsOnScroll.visible) {
                        SegmentedTabRow(
                            tabs = tabs,
                            selectedIndex = currentPage,
                            onSelect = { index -> scope.launch { state.animateScrollToPage(index) } },
                        )
                    }
                } else {
                    PillTabRow(
                        tabCount = tabs.size,
                        selectedIndex = currentPage,
                        onSelect = { index -> scope.launch { state.animateScrollToPage(index) } },
                        modifier = Modifier.zIndex(1f),
                    ) { index ->
                        TabText(
                            text = stringResource(tabs[index].titleRes),
                            badgeCount = tabs[index].badgeNumber,
                        )
                    }
                }
                pager(PaddingValues(bottom = bottomPadding))
            }
        } else {
            val chromeScroll = remember { TabChromeScrollState() }
            TabChromeOverlay(
                opacity = topBarOpacity,
                scroll = chromeScroll,
                contentPadding = PaddingValues(
                    start = contentPadding.calculateStartPadding(layoutDirection),
                    end = contentPadding.calculateEndPadding(layoutDirection),
                ),
                tabsDrop = overlayTabsDrop,
                toolbar = { toolbar(it) },
                background = overlayBackground,
                tabs = { chromeColors ->
                    OverlaySegmentTabs(
                        modifier = Modifier.chromeDragScroll(pageScrollState(state.currentPage), chromeScroll),
                        segments = overlaySegments,
                        selectedIndex = currentPage,
                        opacity = topBarOpacity,
                        colors = chromeColors,
                        onSelect = { page ->
                            scope.launch {
                                launch { chromeScroll.expand() }
                                if (page == state.currentPage) {
                                    scrollPageToTop(page)
                                } else {
                                    state.animateScrollToPage(page)
                                }
                            }
                        },
                    )
                },
            ) { chromeHeight ->
                pager(PaddingValues(top = chromeHeight, bottom = bottomPadding))
            }
        }
    }
}

data class TabContent(
    val titleRes: StringResource,
    val badgeNumber: Int? = null,
    val searchEnabled: Boolean = false,
    /** Opens a page for the search, for a tab that has none of its own. */
    val onClickSearch: (() -> Unit)? = null,
    val actions: List<AppBar.AppBarAction> = listOf(),
    val content: @Composable (contentPadding: PaddingValues, snackbarHostState: SnackbarHostState) -> Unit,
    val numberTitle: Int = 0,
    val cancelAction: () -> Unit = {},
    val navigateUp: (() -> Unit)? = null,
    val icon: ImageVector? = null,
    val subtitle: String? = null,
    /** What the tab holds in a few words, for the tabs that are drawn as cards. */
    val summary: String? = null,
)

// Keeps the first row of a page off the tabs, whether they ride a hero or are pinned under the toolbar.
val OverlayTabsBottomSpace = 12.dp

/**
 * Segments for [TabChromeOverlay]: a dark see-through panel over the art that turns into the theme's as the bar fills.
 */
@Composable
private fun OverlaySegmentTabs(
    modifier: Modifier,
    segments: List<MediaSegment>,
    selectedIndex: Int,
    opacity: () -> Float,
    colors: TabChromeColors,
    onSelect: (Int) -> Unit,
) {
    val overArtPanel = Color.Black.copy(alpha = 0.35f)
    val solidPanel = MaterialTheme.colorScheme.surfaceContainer
    MediaSegmentTabs(
        modifier = modifier.padding(bottom = OverlayTabsBottomSpace),
        segments = segments,
        selectedIndex = selectedIndex,
        onSelect = onSelect,
        background = { lerp(overArtPanel, solidPanel, opacity().coerceIn(0f, 1f)) },
        accent = colors.accent,
        inactiveContent = colors.content.copy(alpha = 0.78f),
        minHeight = 60.dp,
    )
}

/** Shows the tabs while the content scrolls up and hides them while it scrolls down. */
private class TabsScrollVisibility : NestedScrollConnection {
    var visible by mutableStateOf(true)
        private set

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        when {
            available.y < -SCROLL_SLOP -> visible = false
            available.y > SCROLL_SLOP -> visible = true
        }
        return Offset.Zero
    }
}

private const val SCROLL_SLOP = 1f
