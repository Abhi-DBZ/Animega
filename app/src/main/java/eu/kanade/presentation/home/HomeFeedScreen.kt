package eu.kanade.presentation.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.result.LocalResultEventBus
import androidx.navigation3.runtime.result.ResultEffect
import eu.kanade.domain.history.HistoryMedia
import eu.kanade.domain.ui.model.HomeSection
import eu.kanade.presentation.components.LocalCoverFlights
import eu.kanade.presentation.components.aniListCoverTitle
import eu.kanade.presentation.components.libraryCoverTitle
import eu.kanade.presentation.more.profile.ProfileAvatar
import eu.kanade.presentation.more.profile.rememberAniListAccount
import eu.kanade.presentation.more.settings.screen.SettingsTrackingScreen
import eu.kanade.presentation.more.settings.screen.openSettings
import eu.kanade.presentation.more.settings.widget.MenuItemWidget
import eu.kanade.tachiyomi.data.home.AniListMedia
import eu.kanade.tachiyomi.ui.home.ContinueEntry
import eu.kanade.tachiyomi.ui.home.HomeFeedScreenModel
import eu.kanade.tachiyomi.ui.home.HomeFeedScreenModel.NewEntry
import eu.kanade.tachiyomi.ui.home.HomeFeedScreenModel.State
import eu.kanade.tachiyomi.ui.home.TabEvent
import eu.kanade.tachiyomi.ui.home.TopLevelRoute
import eu.kanade.tachiyomi.ui.home.newUpdatesCount
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.ui.reader.ReaderActivity
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import mihon.app.di.appGraph
import mihon.core.navigation.AiringWeekRoute
import mihon.core.navigation.AnimeRoute
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.MangaRoute
import mihon.core.navigation.TitleInfoRoute
import mihon.core.navigation.TitleSearchRoute
import mihon.core.navigation.UpcomingAnimeRoute
import mihon.presentation.core.util.isTabletUi
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.LocalBottomBarRoom
import tachiyomi.presentation.core.components.material.PullRefresh
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.screens.EmptyScreenAction
import tachiyomi.presentation.core.util.collectAsState
import java.time.LocalTime
import kotlin.time.Duration.Companion.seconds

/**
 * What was being watched and read, what's new in the library, and what's popular on AniList.
 */
@Composable
fun HomeFeedScreen(screenModel: HomeFeedScreenModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val navigator = LocalNavigator.current
    val coverFlights = LocalCoverFlights.current
    val twoPane = isTabletUi()
    val resultEventBus = LocalResultEventBus.current
    val state by screenModel.state.collectAsState()
    val listState = rememberLazyListState()
    val sideListState = rememberLazyListState()
    val onlyLibraryPreference = remember { context.appGraph.uiPreferences.homeCalendarOnlyLibrary }
    val onlyLibrary by onlyLibraryPreference.collectAsState()
    var isRefreshing by remember { mutableStateOf(false) }
    var isEditing by rememberSaveable { mutableStateOf(false) }

    ResultEffect<Unit>(resultKey = TopLevelRoute.Home.reselectEventKey) {
        scope.launch { listState.animateScrollToItem(0) }
        scope.launch { sideListState.animateScrollToItem(0) }
    }

    fun resume(item: ContinueEntry) {
        val (media, entry) = item
        when (media) {
            HistoryMedia.Anime -> {
                val externalPlayer = context.appGraph.playerPreferences.alwaysUseExternalPlayer().get()
                scope.launch {
                    MainActivity.startPlayerActivity(context, entry.titleId, entry.itemId, externalPlayer)
                }
            }

            HistoryMedia.Manga -> context.startActivity(
                ReaderActivity.newIntent(context, entry.titleId, entry.itemId),
            )
        }
    }

    fun openTitle(media: HistoryMedia, id: Long) {
        navigator.push(if (media == HistoryMedia.Anime) AnimeRoute(id) else MangaRoute(id))
    }

    // Something from AniList opens from the library, or else gets a page about it
    fun openChartItem(media: HistoryMedia, item: AniListMedia) {
        scope.launch {
            val id = screenModel.findInLibrary(media, item)
            if (id != null) {
                coverFlights?.redirect(from = aniListCoverTitle(item.id), to = libraryCoverTitle(media, id))
                openTitle(media, id)
            } else {
                navigator.push(TitleInfoRoute(item.id, anime = media == HistoryMedia.Anime))
            }
        }
    }

    val topBar = @Composable {
        HomeTopBar(
            onClickSearch = { navigator.push(TitleSearchRoute) },
            onClickUpdates = { resultEventBus.sendResult<TabEvent>(TabEvent.Updates) },
            onClickProfile = { navigator.openSettings(SettingsTrackingScreen, twoPane = twoPane) },
        )
    }

    // Rows below each other form a group
    fun LazyListScope.menuSection(section: HomeSection, shown: List<HomeSection>, onClick: () -> Unit) {
        val index = shown.indexOf(section)
        val isFirst = shown.getOrNull(index - 1) !in MenuSections
        item(key = section.name) {
            val isUpdates = section == HomeSection.LibraryUpdates
            MenuItemWidget(
                title = stringResource(section.titleRes),
                subtitle = stringResource(
                    if (isUpdates) TLMR.strings.library_updates_summary else TLMR.strings.home_history_summary,
                ),
                icon = section.icon,
                badgeCount = if (isUpdates) newUpdatesCount() else 0,
                isFirst = isFirst,
                isLast = shown.getOrNull(index + 1) !in MenuSections,
                onClick = onClick,
                modifier = Modifier.padding(top = if (isFirst) 20.dp else 0.dp),
            )
        }
    }

    fun LazyListScope.homeSection(section: HomeSection, shown: List<HomeSection>, content: State) {
        val openUpdates: () -> Unit = { resultEventBus.sendResult<TabEvent>(TabEvent.Updates) }
        when (section) {
            HomeSection.KeepGoing -> rowSection(section, content.otherEntries) { items ->
                ContinueRow(
                    items = items,
                    onResume = ::resume,
                    onOpenTitle = { openTitle(it.media, it.entry.titleId) },
                )
            }

            HomeSection.NewEpisodes -> rowSection(section, content.newEpisodes, openUpdates) { items ->
                PosterRow(
                    place = section.name,
                    posters = items.map {
                        it.toPoster(HistoryMedia.Anime) { openTitle(HistoryMedia.Anime, it.titleId) }
                    },
                )
            }

            HomeSection.NewChapters -> rowSection(section, content.newChapters, openUpdates) { items ->
                PosterRow(
                    place = section.name,
                    posters = items.map {
                        it.toPoster(HistoryMedia.Manga) { openTitle(HistoryMedia.Manga, it.titleId) }
                    },
                )
            }

            HomeSection.LibraryUpdates -> menuSection(section, shown, openUpdates)

            HomeSection.History -> menuSection(section, shown) {
                resultEventBus.sendResult<TabEvent>(TabEvent.History)
            }

            HomeSection.TrendingAnime -> if (content.charts.data == null && content.charts.isLoading) {
                item(key = section.name) {
                    HomeSectionHeader(title = stringResource(section.titleRes))
                    TrendingSkeleton()
                }
            } else {
                rowSection(section, content.charts.data?.trendingAnime.orEmpty()) { items ->
                    TrendingRow(items = items, onClick = { openChartItem(HistoryMedia.Anime, it) })
                }
            }

            HomeSection.Calendar -> item(key = section.name) {
                HomeSectionHeader(
                    title = stringResource(section.titleRes),
                    onClick = { navigator.push(if (onlyLibrary) UpcomingAnimeRoute else AiringWeekRoute) },
                )
                HomeCalendar(
                    airingWeek = content.airingWeek,
                    upcoming = content.upcomingEpisodes,
                    onlyLibrary = onlyLibrary,
                    onChangeOnlyLibrary = onlyLibraryPreference::set,
                    onRetry = screenModel::retryAiringWeek,
                    onShowDay = screenModel::setToday,
                    onOpenAnime = { libraryId, episode ->
                        if (libraryId != null) {
                            openTitle(HistoryMedia.Anime, libraryId)
                        } else if (episode != null) {
                            navigator.push(TitleInfoRoute(episode.media.id, anime = true))
                        }
                    },
                )
            }

            HomeSection.Suggestions -> {
                val suggestions = content.suggestions ?: return
                item(key = section.name) {
                    HomeSectionHeader(
                        title = stringResource(
                            when (suggestions.media) {
                                HistoryMedia.Anime -> MR.strings.because_you_watched
                                HistoryMedia.Manga -> MR.strings.because_you_read
                            },
                            suggestions.title,
                        ),
                    )
                    PosterRow(
                        place = section.name,
                        posters = suggestions.items.map { item ->
                            item.toPoster { openChartItem(suggestions.media, item) }
                        },
                    )
                }
            }

            HomeSection.ComingSoon -> rowSection(section, content.charts.data?.upcomingAnime.orEmpty()) { items ->
                PosterRow(
                    place = section.name,
                    posters = items.map { it.toPoster { openChartItem(HistoryMedia.Anime, it) } },
                )
            }

            HomeSection.TrendingManga -> rowSection(section, content.charts.data?.trendingManga.orEmpty()) { items ->
                PosterRow(
                    place = section.name,
                    posters = items.map { item ->
                        item.toPoster { openChartItem(HistoryMedia.Manga, item) }.copy(subtitle = null)
                    },
                )
            }
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        PullRefresh(
            refreshing = isRefreshing,
            enabled = true,
            onRefresh = {
                val started = screenModel.updateLibrary()
                context.toast(if (started) MR.strings.updating_library else MR.strings.update_already_running)
                scope.launch {
                    // The update goes on in the background and shows its own notification
                    isRefreshing = true
                    delay(1.seconds)
                    isRefreshing = false
                }
            },
            indicatorPadding = WindowInsets.statusBars.asPaddingValues(),
        ) {
            val content = state
            when {
                content == null || content.isLoading -> HomeSkeleton(topBar = topBar)

                content.isEmpty -> Column {
                    topBar()
                    EmptyScreen(
                        stringRes = TLMR.strings.home_empty,
                        actions = listOf(
                            EmptyScreenAction(
                                stringRes = TLMR.strings.empty_library_action,
                                icon = Icons.Outlined.Search,
                                onClick = { navigator.push(TitleSearchRoute) },
                            ),
                        ),
                        icon = Icons.Outlined.Home,
                    )
                }

                else -> {
                    val shown = content.sections.filter { it.isShown }.map { it.section }
                    val (side, main) = shown.partition { twoPane && it in SideSections }
                    Row {
                        LazyColumn(
                            modifier = Modifier
                                .weight(MAIN_WEIGHT)
                                .fillMaxHeight(),
                            state = listState,
                            contentPadding = PaddingValues(bottom = 16.dp + LocalBottomBarRoom.current),
                        ) {
                            item(key = "hero") {
                                if (content.heroes.isEmpty()) {
                                    topBar()
                                } else {
                                    HomeHero(
                                        items = content.heroes,
                                        onResume = ::resume,
                                        onOpenTitle = { openTitle(it.media, it.entry.titleId) },
                                        topBar = topBar,
                                    )
                                }
                            }
                            main.forEach { homeSection(it, main, content) }
                            if (side.isEmpty()) editButton(onClick = { isEditing = true })
                        }
                        if (side.isNotEmpty()) {
                            SideColumn(listState = sideListState) {
                                side.forEach { homeSection(it, side, content) }
                                editButton(onClick = { isEditing = true })
                            }
                        }
                    }
                    if (isEditing) {
                        HomeEditSheet(
                            sections = content.sections,
                            onChange = screenModel::setSections,
                            onReset = screenModel::resetSections,
                            onDismissRequest = { isEditing = false },
                        )
                    }
                }
            }
        }

        // Keeps the clock readable once a list scrolls below it
        val isScrolled by remember {
            derivedStateOf { listState.isScrolled || sideListState.isScrolled }
        }
        if (isScrolled) {
            Box(contentAlignment = Alignment.TopCenter) {
                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsTopHeight(WindowInsets.statusBars)
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)),
                )
            }
        }
    }
}

/** On a tablet these are next to the rest, where they need less scrolling to. */
private val SideSections = setOf(HomeSection.Calendar, HomeSection.NewEpisodes, HomeSection.TrendingManga)

/** These are a single row that opens a page. */
private val MenuSections = setOf(HomeSection.LibraryUpdates, HomeSection.History)

private const val MAIN_WEIGHT = 1.25f

private val LazyListState.isScrolled: Boolean
    get() = firstVisibleItemIndex > 0 || firstVisibleItemScrollOffset > 0

@Composable
private fun RowScope.SideColumn(
    listState: LazyListState,
    content: LazyListScope.() -> Unit,
) {
    val statusBarHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    LazyColumn(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight(),
        state = listState,
        contentPadding = PaddingValues(top = statusBarHeight, bottom = 16.dp),
        content = content,
    )
}

private fun <T> LazyListScope.rowSection(
    section: HomeSection,
    items: List<T>,
    onClickTitle: (() -> Unit)? = null,
    content: @Composable (List<T>) -> Unit,
) {
    if (items.isEmpty()) return
    item(key = section.name) {
        HomeSectionHeader(title = stringResource(section.titleRes), onClick = onClickTitle)
        content(items)
    }
}

private fun LazyListScope.editButton(onClick: () -> Unit) {
    item(key = "edit") {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 28.dp, bottom = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            FilledTonalButton(onClick = onClick) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(TLMR.strings.home_edit))
            }
        }
    }
}

@Composable
private fun HomeTopBar(
    onClickSearch: () -> Unit,
    onClickUpdates: () -> Unit,
    onClickProfile: () -> Unit,
) {
    val account by rememberAniListAccount()
    Row(
        modifier = Modifier
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onClickProfile)
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ProfileAvatar(account = account, size = 40.dp)
            Column {
                Text(
                    text = homeGreeting(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = account?.name ?: stringResource(TLMR.strings.profile_title),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        FilledTonalIconButton(onClick = onClickSearch) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = stringResource(MR.strings.action_search),
            )
        }
        val updatesCount = newUpdatesCount()
        BadgedBox(
            badge = {
                if (updatesCount > 0) Badge { Text(text = updatesCount.toString()) }
            },
        ) {
            FilledTonalIconButton(onClick = onClickUpdates) {
                Icon(
                    imageVector = Icons.Default.Notifications,
                    contentDescription = stringResource(MR.strings.label_recent_updates),
                )
            }
        }
    }
}

@Composable
private fun NewEntry.toPoster(media: HistoryMedia, onClick: () -> Unit) = Poster(
    id = titleId,
    title = title,
    subtitle = if (count == 1) itemName else stringResource(TLMR.strings.home_new_count, count),
    cover = coverData,
    coverTitle = libraryCoverTitle(media, titleId),
    onClick = onClick,
)

@Composable
internal fun AniListMedia.toPoster(onClick: () -> Unit) = Poster(
    id = id,
    title = title,
    subtitle = startLabel(startDate),
    cover = coverUrl,
    coverTitle = aniListCoverTitle(id),
    onClick = onClick,
)

@Composable
private fun homeGreeting(): String {
    return stringResource(
        when (LocalTime.now().hour) {
            in 5..11 -> TLMR.strings.home_greeting_morning
            in 12..16 -> TLMR.strings.home_greeting_afternoon
            else -> TLMR.strings.home_greeting_evening
        },
    )
}
