package eu.kanade.presentation.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.DayLabelStyle
import eu.kanade.presentation.components.dayLabelText
import eu.kanade.presentation.more.settings.widget.PreferenceCard
import eu.kanade.presentation.more.settings.widget.groupedRowShape
import eu.kanade.presentation.updates.components.rememberNow
import eu.kanade.tachiyomi.data.reminder.toReminder
import eu.kanade.tachiyomi.ui.home.AiringItem
import eu.kanade.tachiyomi.ui.home.AiringWeekScreenModel
import eu.kanade.tachiyomi.ui.home.AiringWeekScreenModel.State
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import mihon.app.di.appGraph
import mihon.core.navigation.AnimeRoute
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.TitleInfoRoute
import mihon.domain.calendar.dayLabel
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.screens.EmptyScreenAction
import tachiyomi.presentation.core.screens.LoadingScreen
import kotlin.time.Instant

/** What airs in the next seven days, everywhere or only from the library, with a bell to be reminded of an episode. */
@Composable
fun AiringWeekScreen() {
    val screenModel = metroViewModel<AiringWeekScreenModel>()
    val navigator = LocalNavigator.current
    val state by screenModel.state.collectAsState()
    Scaffold(
        topBar = { scrollBehavior ->
            AppBar(
                title = stringResource(TLMR.strings.airing_week_title),
                navigateUp = navigator::pop,
                scrollBehavior = scrollBehavior,
            )
        },
    ) { contentPadding ->
        when (val current = state) {
            State.Loading -> LoadingScreen(modifier = Modifier.padding(contentPadding))

            State.Failed -> EmptyScreen(
                stringRes = TLMR.strings.title_search_failed,
                modifier = Modifier.padding(contentPadding),
                actions = listOf(
                    EmptyScreenAction(MR.strings.action_retry, Icons.Outlined.Refresh, screenModel::load),
                ),
                icon = Icons.Outlined.CloudOff,
                heading = TLMR.strings.source_load_failed,
            )

            is State.Loaded -> AiringWeek(
                items = current.items,
                contentPadding = contentPadding,
                onShowDay = screenModel::setToday,
            )
        }
    }
}

@Composable
private fun AiringWeek(items: List<AiringItem>, contentPadding: PaddingValues, onShowDay: (LocalDate) -> Unit) {
    var onlyLibrary by rememberSaveable { mutableStateOf(false) }
    val shown = remember(items, onlyLibrary) { if (onlyLibrary) items.filter { it.libraryId != null } else items }
    val rows = remember(shown) { shown.toWeekRows() }
    val now = rememberNow()
    val today = remember(now) { now.toLocalDateTime(TimeZone.currentSystemDefault()).date }
    val currentOnShowDay by rememberUpdatedState(onShowDay)
    LaunchedEffect(today) { currentOnShowDay(today) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val shownDay by remember(rows) { derivedStateOf { rows.getOrNull(listState.firstVisibleItemIndex)?.day } }
    val layoutDirection = LocalLayoutDirection.current

    Column(
        modifier = Modifier.padding(
            start = contentPadding.calculateStartPadding(layoutDirection),
            top = contentPadding.calculateTopPadding(),
            end = contentPadding.calculateEndPadding(layoutDirection),
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = !onlyLibrary,
                onClick = { onlyLibrary = false },
                label = { Text(text = stringResource(MR.strings.all)) },
            )
            FilterChip(
                selected = onlyLibrary,
                onClick = { onlyLibrary = true },
                label = { Text(text = stringResource(TLMR.strings.title_search_in_library)) },
            )
        }
        WeekCard(
            today = today,
            selectedDay = shownDay,
            counts = remember(shown) { shown.groupingBy { it.day }.eachCount() },
            onClickDay = { day ->
                val index = rows.indexOfFirst { it.day == day }
                if (index >= 0) scope.launch { listState.animateScrollToItem(index) }
            },
            modifier = Modifier.padding(vertical = 4.dp),
        )
        if (rows.isEmpty()) {
            EmptyScreen(
                stringRes = if (onlyLibrary) TLMR.strings.airing_week_empty else MR.strings.no_results_found,
                icon = Icons.Outlined.CalendarMonth,
            )
            return@Column
        }
        AiringList(
            rows = rows,
            now = now,
            today = today,
            listState = listState,
            bottomPadding = contentPadding.calculateBottomPadding() + 16.dp,
        )
    }
}

@Composable
private fun AiringList(
    rows: List<WeekRow>,
    now: Instant,
    today: LocalDate,
    listState: LazyListState,
    bottomPadding: Dp,
) {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val reminders by remember { context.appGraph.airingReminders.changes() }.collectAsState(emptyList())
    val reminded = remember(reminders) { reminders.mapTo(HashSet()) { it.mediaId to it.episode } }
    val toggleReminder = rememberReminderToggle()
    LazyColumn(state = listState, contentPadding = PaddingValues(bottom = bottomPadding)) {
        items(items = rows, key = { it.key }, contentType = { it::class }) { row ->
            when (row) {
                is WeekRow.Day -> Text(
                    text = dayLabelText(dayLabel(row.day, today), DayLabelStyle.Full),
                    modifier = Modifier.padding(start = 20.dp, top = 16.dp, end = 20.dp, bottom = 8.dp),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )

                is WeekRow.Episode -> {
                    val episode = row.item.episode
                    PreferenceCard(shape = groupedRowShape(isFirst = row.isFirst, isLast = row.isLast)) {
                        AiringRow(
                            place = AIRING_WEEK_PLACE,
                            coverTitle = row.item.coverTitle,
                            cover = episode.media.coverUrl,
                            title = episode.media.title,
                            episode = episode.episode,
                            airingAt = remember(episode) { Instant.fromEpochSeconds(episode.airingAt) },
                            now = now,
                            isToday = row.day == today,
                            isInLibrary = row.item.libraryId != null,
                            isReminded = (episode.media.id to episode.episode) in reminded,
                            onClick = {
                                val id = row.item.libraryId
                                navigator.push(
                                    if (id != null) AnimeRoute(id) else TitleInfoRoute(episode.media.id, anime = true),
                                )
                            },
                            onClickReminder = { toggleReminder(episode.toReminder()) },
                        )
                    }
                }
            }
        }
    }
}

private const val AIRING_WEEK_PLACE = "airingWeek"

private sealed interface WeekRow {
    val key: String
    val day: LocalDate

    data class Day(override val day: LocalDate) : WeekRow {
        override val key = day.toString()
    }

    /** One of the episodes of a day, with its place in their group. */
    data class Episode(val item: AiringItem, val isFirst: Boolean, val isLast: Boolean) : WeekRow {
        override val key = "${item.episode.media.id}-${item.episode.episode}"
        override val day = item.day
    }
}

private fun List<AiringItem>.toWeekRows(): List<WeekRow> = buildList {
    this@toWeekRows.groupBy { it.day }.forEach { (day, items) ->
        add(WeekRow.Day(day))
        items.forEachIndexed { index, item ->
            add(WeekRow.Episode(item, isFirst = index == 0, isLast = index == items.lastIndex))
        }
    }
}
