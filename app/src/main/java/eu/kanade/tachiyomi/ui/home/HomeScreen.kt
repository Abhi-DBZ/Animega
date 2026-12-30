package eu.kanade.tachiyomi.ui.home

import androidx.activity.ComponentActivity
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.expandVertically
import androidx.compose.animation.graphics.ExperimentalAnimationGraphicsApi
import androidx.compose.animation.graphics.res.animatedVectorResource
import androidx.compose.animation.graphics.res.rememberAnimatedVectorPainter
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.result.LocalResultEventBus
import androidx.navigation3.runtime.result.ResultEffect
import androidx.navigation3.scene.Scene
import eu.kanade.domain.ui.model.BarStyle
import eu.kanade.domain.ui.model.rememberBarTabs
import eu.kanade.presentation.components.LocalBarToolsHost
import eu.kanade.presentation.more.settings.screen.openSettings
import eu.kanade.presentation.util.rememberAnimatedVectorPainter
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.ui.browse.BrowseTab
import eu.kanade.tachiyomi.ui.history.HistoriesTab
import eu.kanade.tachiyomi.ui.library.SecretCategoryLock
import eu.kanade.tachiyomi.ui.library.anime.AnimeLibrarySearchEvent
import eu.kanade.tachiyomi.ui.library.anime.AnimeLibraryTab
import eu.kanade.tachiyomi.ui.library.manga.MangaLibrarySearchEvent
import eu.kanade.tachiyomi.ui.library.manga.MangaLibraryTab
import eu.kanade.tachiyomi.ui.more.MoreTab
import eu.kanade.tachiyomi.ui.player.CastManager
import eu.kanade.tachiyomi.ui.player.cast.CastBackend
import eu.kanade.tachiyomi.ui.player.cast.CastControls
import eu.kanade.tachiyomi.ui.player.cast.CastMiniController
import eu.kanade.tachiyomi.ui.player.cast.components.ConnectedCast
import eu.kanade.tachiyomi.ui.player.cast.components.rememberConnectedCast
import eu.kanade.tachiyomi.ui.player.cast.dlna.DlnaMiniController
import eu.kanade.tachiyomi.ui.updates.UpdatesTab
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.serialization.Serializable
import mihon.app.di.appGraph
import mihon.core.navigation.AnimeRoute
import mihon.core.navigation.DownloadQueueRoute
import mihon.core.navigation.ExtensionsRoute
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.MangaRoute
import mihon.core.navigation.Navigator
import mihon.core.navigation.NavigatorDisplay
import mihon.core.navigation.SettingsSearchRoute
import mihon.core.navigation.TitleSearchRoute
import mihon.core.navigation.rememberNavigator
import mihon.presentation.core.util.isTabletUi
import soup.compose.material.motion.animation.materialSharedAxisX
import soup.compose.material.motion.animation.rememberSlideDistance
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.components.material.LocalBottomBarRoom
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.accent
import tachiyomi.presentation.core.util.collectAsState

@Serializable
sealed interface TopLevelRoute : NavKey {

    val reselectEventKey: String
        get() = "TabReselectEvent:$this"

    /** For a button outside of the page that starts its search. */
    val searchEventKey: String
        get() = "TabSearchEvent:$this"

    @Composable
    fun options(isSelected: Boolean): TabOptions

    @Serializable
    data object Home : TopLevelRoute {
        @Composable
        override fun options(isSelected: Boolean): TabOptions {
            return TabOptions(
                title = stringResource(MR.strings.label_home),
                icon = rememberVectorPainter(if (isSelected) Icons.Filled.Home else Icons.Outlined.Home),
            )
        }
    }

    @Serializable
    data object AnimeLibrary : TopLevelRoute {
        @OptIn(ExperimentalAnimationGraphicsApi::class)
        @Composable
        override fun options(isSelected: Boolean): TabOptions {
            val image = AnimatedImageVector.animatedVectorResource(R.drawable.anim_animelibrary_leave)
            return TabOptions(
                title = stringResource(AYMR.strings.label_anime_library),
                icon = rememberAnimatedVectorPainter(image, isSelected),
            )
        }
    }

    @Serializable
    data object MangaLibrary : TopLevelRoute {
        @OptIn(ExperimentalAnimationGraphicsApi::class)
        @Composable
        override fun options(isSelected: Boolean): TabOptions {
            val image = AnimatedImageVector.animatedVectorResource(R.drawable.anim_library_enter)
            return TabOptions(
                title = stringResource(AYMR.strings.label_manga_library),
                icon = rememberAnimatedVectorPainter(image, isSelected),
            )
        }
    }

    @Serializable
    data object Updates : TopLevelRoute {
        @Composable
        override fun options(isSelected: Boolean): TabOptions {
            val image = AnimatedImageVector.animatedVectorResource(R.drawable.anim_updates_enter)
            return TabOptions(
                title = stringResource(MR.strings.label_recent_updates),
                icon = rememberAnimatedVectorPainter(image, isSelected),
            )
        }
    }

    @Serializable
    data object History : TopLevelRoute {
        @Composable
        override fun options(isSelected: Boolean): TabOptions {
            val image = AnimatedImageVector.animatedVectorResource(R.drawable.anim_history_enter)
            return TabOptions(
                title = stringResource(MR.strings.history),
                icon = rememberAnimatedVectorPainter(image, isSelected),
            )
        }
    }

    @Serializable
    data object Browse : TopLevelRoute {
        @Composable
        override fun options(isSelected: Boolean): TabOptions {
            val image = AnimatedImageVector.animatedVectorResource(R.drawable.anim_browse_enter)
            return TabOptions(
                title = stringResource(MR.strings.browse),
                icon = rememberAnimatedVectorPainter(image, isSelected),
            )
        }
    }

    @Serializable
    data object More : TopLevelRoute {
        @Composable
        override fun options(isSelected: Boolean): TabOptions {
            val enter = AnimatedImageVector.animatedVectorResource(R.drawable.anim_more_enter)
            val exit = AnimatedImageVector.animatedVectorResource(R.drawable.animated_more_exit)
            return TabOptions(
                title = stringResource(MR.strings.label_more),
                icon = rememberAnimatedVectorPainter(enter, exit, isSelected),
            )
        }
    }
}

@Composable
fun HomeScreen() {
    val context = LocalContext.current
    val appGraph = remember(context) { context.appGraph }
    val uiPreferences = appGraph.uiPreferences
    val barTabs = rememberBarTabs()
    val navigator = LocalNavigator.current
    val resultEventBus = LocalResultEventBus.current
    val alwaysShowLabel by uiPreferences.bottomBarLabels.collectAsState()

    val activity = context as? ComponentActivity
    val preferences = appGraph.preferenceStore
    val castManager = remember { CastManager(activity!!, preferences) }

    LaunchedEffect(Unit) {
        // The direct backend only scans while the cast sheet is open.
        if (castManager.backend == CastBackend.GOOGLE_CAST) castManager.startDeviceDiscovery()
        castManager.reconnect()
    }

    val startScreen by uiPreferences.startScreen.collectAsState()
    val startTab = remember(startScreen, barTabs) {
        listOf(startScreen.tab, TopLevelRoute.Home).firstOrNull { it in barTabs.inBar } ?: TopLevelRoute.AnimeLibrary
    }

    val tabNavigator = rememberNavigator(startTab)
    var bottomNavVisible by remember { mutableStateOf(true) }

    ResultEffect<ShowBottomNavEvent> {
        bottomNavVisible = it.visible
    }

    // A tab that was moved to More can't stay open here, as the bar has no way back from it
    LaunchedEffect(barTabs) {
        if (tabNavigator.routes.first() !in barTabs.inBar) tabNavigator.replaceRoot(startTab)
        if (tabNavigator.current !in barTabs.inBar) tabNavigator.replaceAll(startTab)
    }

    val tabletUi = isTabletUi()
    val barStyle by uiPreferences.barStyle.collectAsState()
    val barHasGlass by uiPreferences.barHasGlass.collectAsState()
    val barHidesOnScroll by uiPreferences.barHidesOnScroll.collectAsState()
    val hasGlass = barHasGlass && canBlurBehindBar
    // The default bar stays below the page unless it needs the page behind it
    val barFloats = !tabletUi && (barStyle != BarStyle.DEFAULT || hasGlass || barHidesOnScroll)
    val floatingBar = rememberFloatingBarState(barStyle, barHidesOnScroll, tabNavigator.current)
    val homeBarTabs = HomeBarTabs(
        routes = barTabs.inBar,
        open = tabNavigator.current,
        onOpen = tabNavigator::replaceAll,
        onReselect = { resultEventBus.sendResult(resultKey = it.reselectEventKey, result = Unit) },
    )
    fun search() {
        val tools = floatingBar.toolsHost.tools
        when (val tab = tabNavigator.current) {
            TopLevelRoute.Browse -> homeBarTabs.onReselect(TopLevelRoute.Browse)

            TopLevelRoute.History ->
                resultEventBus.sendResult(resultKey = TopLevelRoute.History.searchEventKey, result = Unit)

            TopLevelRoute.More -> navigator.openSettings(SettingsSearchRoute(), twoPane = false)

            else -> {
                val isLibrary = tab == TopLevelRoute.AnimeLibrary || tab == TopLevelRoute.MangaLibrary
                if (isLibrary && tools != null) tools.onSearch() else navigator.push(TitleSearchRoute)
            }
        }
    }

    Row(modifier = Modifier.fillMaxSize()) {
        if (tabletUi) {
            NavigationRail {
                barTabs.inBar.fastForEach {
                    NavigationRailItem(it, tabNavigator, alwaysShowLabel)
                }
            }
        }
        Scaffold(
            bottomBar = {
                if (!tabletUi && !barFloats) {
                    Column {
                        AnimatedVisibility(
                            visible = isMiniPlayerShown(castManager),
                            enter = expandVertically(),
                            exit = shrinkVertically(),
                        ) {
                            MiniPlayer(castManager)
                        }

                        AnimatedVisibility(
                            visible = bottomNavVisible,
                            enter = expandVertically(),
                            exit = shrinkVertically(),
                        ) {
                            HomeBottomBar(tabs = homeBarTabs, alwaysShowLabel = alwaysShowLabel)
                        }
                    }
                }
            },
            contentWindowInsets = WindowInsets(0),
        ) { contentPadding ->
            BarStage(
                hasGlass = barFloats && hasGlass,
                modifier = Modifier
                    .padding(contentPadding)
                    .consumeWindowInsets(contentPadding),
                bar = {
                    if (barFloats) {
                        FloatingHomeBar(
                            state = floatingBar,
                            isShown = bottomNavVisible,
                            tabs = homeBarTabs,
                            onSearch = ::search,
                            alwaysShowLabel = alwaysShowLabel,
                            miniPlayer = if (isMiniPlayerShown(castManager)) {
                                { MiniPlayer(castManager) }
                            } else {
                                null
                            },
                            modifier = Modifier.align(Alignment.BottomCenter),
                        )
                    }
                },
            ) {
                val tabStateHolder = rememberSaveableStateHolder()
                val slideDistance = rememberSlideDistance(TAB_SLIDE_DISTANCE)
                CompositionLocalProvider(
                    LocalBarToolsHost provides floatingBar.toolsHost.takeIf { barFloats },
                    LocalBottomBarRoom provides if (barFloats) {
                        floatingBar.room(isShown = bottomNavVisible, tabCount = barTabs.inBar.size)
                    } else {
                        0.dp
                    },
                ) {
                    NavigatorDisplay(
                        navigator = tabNavigator,
                        modifier = if (barFloats) Modifier.nestedScroll(floatingBar.scroll) else Modifier,
                        entryDecorators = listOf(
                            remember(tabStateHolder) {
                                NavEntryDecorator { entry ->
                                    tabStateHolder.SaveableStateProvider(entry.contentKey) { entry.Content() }
                                }
                            },
                        ),
                        transitionSpec = { tabTransition(barTabs.inBar, slideDistance) },
                        popTransitionSpec = { tabTransition(barTabs.inBar, slideDistance) },
                        predictivePopTransitionSpec = { tabTransition(barTabs.inBar, slideDistance) },
                        entryProvider = entryProvider {
                            entry<TopLevelRoute.Home> {
                                HomeTab()
                            }
                            entry<TopLevelRoute.AnimeLibrary> {
                                AnimeLibraryTab()
                            }
                            entry<TopLevelRoute.MangaLibrary> {
                                MangaLibraryTab()
                            }
                            entry<TopLevelRoute.Updates> {
                                UpdatesTab()
                            }
                            entry<TopLevelRoute.History> {
                                HistoriesTab()
                            }
                            entry<TopLevelRoute.Browse> {
                                BrowseTab()
                            }
                            entry<TopLevelRoute.More> {
                                MoreTab()
                            }
                        },
                    )
                }
            }
        }
    }

    // Leaving the library for another tab locks its secret categories again
    LaunchedEffect(tabNavigator.current) {
        SecretCategoryLock.onHomeTabShown(tabNavigator.current)
    }

    ResultEffect<TabEvent> {
        val route = when (it) {
            is TabEvent.Home -> if (TopLevelRoute.Home in barTabs.inBar) {
                TopLevelRoute.Home
            } else {
                TopLevelRoute.AnimeLibrary
            }

            is TabEvent.AnimeLibrary -> {
                if (it.query != null) resultEventBus.sendResult(AnimeLibrarySearchEvent(it.query))
                TopLevelRoute.AnimeLibrary
            }

            is TabEvent.MangaLibrary -> {
                if (it.query != null) resultEventBus.sendResult(MangaLibrarySearchEvent(it.query))
                TopLevelRoute.MangaLibrary
            }

            TabEvent.Updates -> TopLevelRoute.Updates

            TabEvent.History -> TopLevelRoute.History

            is TabEvent.Browse -> TopLevelRoute.Browse

            is TabEvent.More -> TopLevelRoute.More
        }
        // Without a place in the bar these open on top of the current tab, like from More
        if (route in barTabs.inMore) navigator.push(route) else tabNavigator.replaceAll(route)

        if (it is TabEvent.AnimeLibrary && it.animeIdToOpen != null) {
            navigator.push(AnimeRoute(it.animeIdToOpen))
        }
        if (it is TabEvent.MangaLibrary && it.mangaIdToOpen != null) {
            navigator.push(MangaRoute(it.mangaIdToOpen))
        }
        if (it is TabEvent.Browse && it.toExtensions) {
            navigator.push(ExtensionsRoute(anime = it.anime))
        }
        if (it is TabEvent.More && it.toDownloads) {
            navigator.push(DownloadQueueRoute)
        }
    }
}

@Composable
private fun isMiniPlayerShown(castManager: CastManager): Boolean {
    val context = LocalContext.current
    val castState by castManager.castState.collectAsState()
    val isConnected = castState == CastManager.CastState.CONNECTED || rememberConnectedCast() == ConnectedCast.DLNA
    val castControls by remember { context.appGraph.playerPreferences.castControls() }.collectAsState()
    return isConnected && castControls == CastControls.MINI_PLAYER
}

/** What plays on the TV. */
@Composable
private fun MiniPlayer(castManager: CastManager) {
    val modifier = Modifier
        .fillMaxWidth()
        .background(MaterialTheme.colorScheme.surfaceVariant)
    if (rememberConnectedCast() == ConnectedCast.DLNA) {
        DlnaMiniController(modifier)
    } else {
        CastMiniController(castManager = castManager, modifier = modifier)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NavigationRailItem(
    tab: TopLevelRoute,
    tabNavigator: Navigator,
    alwaysShowLabel: Boolean,
) {
    val resultEventBus = LocalResultEventBus.current
    val selected = tabNavigator.current == tab
    val options = tab.options(selected)
    val onClick = {
        if (!selected) {
            tabNavigator.replaceAll(tab)
        } else {
            resultEventBus.sendResult(
                resultKey = tab.reselectEventKey,
                result = Unit,
            )
        }
    }
    NavigationRailItem(
        selected = selected,
        onClick = onClick,
        modifier = Modifier.combinedClickable(
            onClick = onClick,
            onLongClick = {
                if (!selected) {
                    tabNavigator.replaceAll(tab)
                }
                resultEventBus.sendResult(
                    resultKey = tab.reselectEventKey,
                    result = Unit,
                )
            },
        ),
        icon = { NavigationIconItem(tab, options) },
        label = {
            Text(
                text = options.title,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        alwaysShowLabel = alwaysShowLabel,
        colors = NavigationRailItemDefaults.colors(
            selectedIconColor = MaterialTheme.colorScheme.onPrimary,
            selectedTextColor = MaterialTheme.colorScheme.accent,
            indicatorColor = MaterialTheme.colorScheme.primary,
        ),
    )
}

/** New episodes and chapters since the updates were last opened, or 0 if they shouldn't be shown. */
@Composable
internal fun newUpdatesCount(): Int {
    val context = LocalContext.current
    val count by produceState(initialValue = 0) {
        val pref = context.appGraph.libraryPreferences
        combine(
            pref.newAnimeUpdatesCount.changes(),
            pref.newMangaUpdatesCount.changes(),
        ) { countAnime, countManga -> countAnime + countManga }
            .collectLatest { value = if (pref.newShowUpdatesCount.get()) it else 0 }
    }
    return count
}

@Composable
internal fun NavigationIconItem(
    tab: TopLevelRoute,
    options: TabOptions,
) {
    val context = LocalContext.current
    BadgedBox(
        badge = {
            when (tab) {
                TopLevelRoute.Updates -> {
                    val count = newUpdatesCount()
                    if (count > 0) {
                        Badge {
                            val desc = pluralStringResource(
                                MR.plurals.notification_chapters_generic,
                                count = count,
                                count,
                            )
                            Text(
                                text = count.toString(),
                                modifier = Modifier.semantics { contentDescription = desc },
                            )
                        }
                    }
                }

                TopLevelRoute.Browse -> {
                    val count by produceState(initialValue = 0) {
                        val pref = context.appGraph.sourcePreferences
                        combine(
                            pref.extensionUpdatesCount.changes(),
                            pref.animeExtensionUpdatesCount.changes(),
                        ) { extCount, animeExtCount -> extCount + animeExtCount }
                            .collectLatest { value = it }
                    }
                    if (count > 0) {
                        Badge {
                            val desc = pluralStringResource(
                                MR.plurals.update_check_notification_ext_updates,
                                count = count,
                                count,
                            )
                            Text(
                                text = count.toString(),
                                modifier = Modifier.semantics { contentDescription = desc },
                            )
                        }
                    }
                }

                else -> {}
            }
        },
    ) {
        Icon(
            painter = options.icon,
            contentDescription = options.title,
            // TODO: https://issuetracker.google.com/u/0/issues/316327367
            tint = LocalContentColor.current,
        )
    }
}

sealed interface TabEvent {
    data object Home : TabEvent
    data class AnimeLibrary(val animeIdToOpen: Long? = null, val query: String? = null) : TabEvent
    data class MangaLibrary(val mangaIdToOpen: Long? = null, val query: String? = null) : TabEvent
    data object Updates : TabEvent
    data object History : TabEvent
    data class Browse(val toExtensions: Boolean = false, val anime: Boolean = false) : TabEvent
    data class More(val toDownloads: Boolean) : TabEvent
}

data class ShowBottomNavEvent(val visible: Boolean)

data class TabOptions(
    val title: String,
    val icon: Painter,
)

private val TAB_SLIDE_DISTANCE = 48.dp

/** Slides towards the opened tab, the way the [tabs] are placed in the bar. */
private fun AnimatedContentTransitionScope<Scene<NavKey>>.tabTransition(
    tabs: List<TopLevelRoute>,
    slideDistance: Int,
): ContentTransform {
    fun position(scene: Scene<NavKey>) = tabs.indexOfFirst { "$it" == scene.entries.lastOrNull()?.contentKey }
    return materialSharedAxisX(
        forward = position(targetState) >= position(initialState),
        slideDistance = slideDistance,
    )
}
