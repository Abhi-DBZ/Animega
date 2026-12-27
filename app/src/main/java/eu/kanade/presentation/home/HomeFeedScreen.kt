package eu.kanade.presentation.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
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
import dev.icerock.moko.resources.StringResource
import eu.kanade.domain.history.HistoryMedia
import eu.kanade.presentation.components.LinkRow
import eu.kanade.presentation.more.profile.ProfileAvatar
import eu.kanade.presentation.more.profile.rememberAniListAccount
import eu.kanade.presentation.more.settings.screen.SettingsTrackingScreen
import eu.kanade.presentation.more.settings.screen.openSettings
import eu.kanade.presentation.more.settings.widget.groupedRowShape
import eu.kanade.tachiyomi.data.home.AniListMedia
import eu.kanade.tachiyomi.ui.home.HomeFeedScreenModel
import eu.kanade.tachiyomi.ui.home.HomeFeedScreenModel.ContinueEntry
import eu.kanade.tachiyomi.ui.home.HomeFeedScreenModel.NewEntry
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
import tachiyomi.presentation.core.components.material.PullRefresh
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.screens.EmptyScreenAction
import tachiyomi.presentation.core.screens.LoadingScreen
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
    val twoPane = isTabletUi()
    val resultEventBus = LocalResultEventBus.current
    val state by screenModel.state.collectAsState()
    val listState = rememberLazyListState()
    var isRefreshing by remember { mutableStateOf(false) }

    ResultEffect<Unit>(resultKey = TopLevelRoute.Home.reselectEventKey) {
        scope.launch { listState.animateScrollToItem(0) }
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
                content == null -> LoadingScreen()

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

                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    state = listState,
                    contentPadding = PaddingValues(bottom = 16.dp),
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
                    section(
                        titleRes = TLMR.strings.home_keep_going,
                        items = content.otherEntries,
                    ) { items ->
                        ContinueRow(
                            items = items,
                            onResume = ::resume,
                            onOpenTitle = { openTitle(it.media, it.entry.titleId) },
                        )
                    }
                    val openUpdates: () -> Unit = { resultEventBus.sendResult<TabEvent>(TabEvent.Updates) }
                    section(TLMR.strings.home_new_episodes, content.newEpisodes, openUpdates) { items ->
                        PosterRow(posters = items.map { it.toPoster { openTitle(HistoryMedia.Anime, it.titleId) } })
                    }
                    section(TLMR.strings.home_new_chapters, content.newChapters, openUpdates) { items ->
                        PosterRow(posters = items.map { it.toPoster { openTitle(HistoryMedia.Manga, it.titleId) } })
                    }
                    section(TLMR.strings.home_trending_anime, content.charts?.trendingAnime.orEmpty()) { items ->
                        TrendingRow(items = items, onClick = { openChartItem(HistoryMedia.Anime, it) })
                    }
                    item(key = "airingWeek") {
                        LinkRow(
                            icon = Icons.Outlined.CalendarMonth,
                            title = stringResource(TLMR.strings.airing_week_title),
                            subtitle = stringResource(TLMR.strings.airing_week_summary),
                            shape = groupedRowShape(isFirst = true, isLast = true),
                            onClick = { navigator.push(AiringWeekRoute) },
                            modifier = Modifier.padding(top = 20.dp),
                        )
                    }
                    section(
                        titleRes = TLMR.strings.home_upcoming_episodes,
                        items = content.upcomingEpisodes,
                        onClickTitle = { navigator.push(UpcomingAnimeRoute) },
                    ) { items ->
                        HomeCalendar(
                            items = items,
                            onClick = { openTitle(HistoryMedia.Anime, it.anime.id) },
                        )
                    }
                    section(TLMR.strings.home_coming_soon, content.charts?.upcomingAnime.orEmpty()) { items ->
                        PosterRow(posters = items.map { it.toPoster { openChartItem(HistoryMedia.Anime, it) } })
                    }
                    section(TLMR.strings.home_trending_manga, content.charts?.trendingManga.orEmpty()) { items ->
                        PosterRow(
                            posters = items.map { item ->
                                item.toPoster { openChartItem(HistoryMedia.Manga, item) }.copy(subtitle = null)
                            },
                        )
                    }
                }
            }
        }

        // Keeps the clock readable once the list scrolls below it
        val isScrolled by remember {
            derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0 }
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

private fun <T> LazyListScope.section(
    titleRes: StringResource,
    items: List<T>,
    onClickTitle: (() -> Unit)? = null,
    content: @Composable (List<T>) -> Unit,
) {
    if (items.isEmpty()) return
    item(key = titleRes.resourceId) {
        HomeSectionHeader(title = stringResource(titleRes), onClick = onClickTitle)
        content(items)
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
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
private fun NewEntry.toPoster(onClick: () -> Unit) = Poster(
    id = titleId,
    title = title,
    subtitle = if (count == 1) itemName else stringResource(TLMR.strings.home_new_count, count),
    cover = coverData,
    onClick = onClick,
)

@Composable
private fun AniListMedia.toPoster(onClick: () -> Unit) = Poster(
    id = id,
    title = title,
    subtitle = startLabel(startDate),
    cover = coverUrl,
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
