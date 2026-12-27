package eu.kanade.presentation.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.result.LocalResultEventBus
import androidx.navigation3.runtime.result.ResultEffect
import eu.kanade.domain.history.HistoryEntry
import eu.kanade.domain.history.HistoryMedia
import eu.kanade.presentation.history.continueTitle
import eu.kanade.tachiyomi.ui.home.HomeFeedScreenModel
import eu.kanade.tachiyomi.ui.home.TabEvent
import eu.kanade.tachiyomi.ui.home.TopLevelRoute
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.ui.reader.ReaderActivity
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import mihon.app.di.appGraph
import mihon.core.navigation.AnimeRoute
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.MangaRoute
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.PullRefresh
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.screens.LoadingScreen
import java.time.LocalTime
import kotlin.time.Duration.Companion.seconds

/**
 * What was being watched and read, followed by what's new in the library.
 */
@Composable
fun HomeFeedScreen(screenModel: HomeFeedScreenModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val navigator = LocalNavigator.current
    val resultEventBus = LocalResultEventBus.current
    val state by screenModel.state.collectAsState()
    val listState = rememberLazyListState()
    var isRefreshing by remember { mutableStateOf(false) }

    ResultEffect<Unit>(resultKey = TopLevelRoute.Home.reselectEventKey) {
        scope.launch { listState.animateScrollToItem(0) }
    }

    fun openEpisode(entry: HistoryEntry) {
        val externalPlayer = context.appGraph.playerPreferences.alwaysUseExternalPlayer().get()
        scope.launch { MainActivity.startPlayerActivity(context, entry.titleId, entry.itemId, externalPlayer) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = homeGreeting(),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = stringResource(MR.strings.app_name),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                },
                actions = {
                    FilledTonalIconButton(onClick = { resultEventBus.sendResult(result = TabEvent.Browse()) }) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = stringResource(MR.strings.action_search),
                        )
                    }
                    FilledIconButton(
                        onClick = { resultEventBus.sendResult(result = TabEvent.Updates) },
                        modifier = Modifier.padding(end = 8.dp),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = stringResource(MR.strings.label_notifications),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
    ) { padding ->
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
            indicatorPadding = padding,
        ) {
            val content = state
            when {
                content == null -> LoadingScreen(modifier = Modifier.padding(padding))

                content.isEmpty -> EmptyScreen(
                    stringRes = TLMR.strings.home_empty,
                    modifier = Modifier.padding(padding),
                )

                else -> LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    state = listState,
                    contentPadding = PaddingValues(bottom = 16.dp),
                ) {
                    continueSection(
                        media = HistoryMedia.Anime,
                        entries = content.continueAnime,
                        onResume = ::openEpisode,
                        onOpenTitle = { navigator.push(AnimeRoute(it.titleId)) },
                    )
                    continueSection(
                        media = HistoryMedia.Manga,
                        entries = content.continueManga,
                        onResume = {
                            context.startActivity(ReaderActivity.newIntent(context, it.titleId, it.itemId))
                        },
                        onOpenTitle = { navigator.push(MangaRoute(it.titleId)) },
                    )
                    if (content.newEpisodes.isNotEmpty()) {
                        item(key = "new_episodes") {
                            HomeSectionHeader(title = stringResource(TLMR.strings.home_new_episodes))
                            NewEntriesRow(
                                entries = content.newEpisodes,
                                onClick = { navigator.push(AnimeRoute(it.titleId)) },
                            )
                        }
                    }
                    if (content.newChapters.isNotEmpty()) {
                        item(key = "new_chapters") {
                            HomeSectionHeader(title = stringResource(TLMR.strings.home_new_chapters))
                            NewEntriesRow(
                                entries = content.newChapters,
                                onClick = { navigator.push(MangaRoute(it.titleId)) },
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun LazyListScope.continueSection(
    media: HistoryMedia,
    entries: List<HistoryEntry>,
    onResume: (HistoryEntry) -> Unit,
    onOpenTitle: (HistoryEntry) -> Unit,
) {
    if (entries.isEmpty()) return
    item(key = "continue_$media") {
        HomeSectionHeader(title = media.continueTitle())
    }
    items(items = entries, key = { "continue_${media}_${it.titleId}" }) { entry ->
        ContinueRow(
            media = media,
            entry = entry,
            onResume = { onResume(entry) },
            onOpenTitle = { onOpenTitle(entry) },
        )
    }
}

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
