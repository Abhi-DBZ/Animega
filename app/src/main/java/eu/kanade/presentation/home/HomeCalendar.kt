package eu.kanade.presentation.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.DayLabelStyle
import eu.kanade.presentation.components.calendar.rememberToday
import eu.kanade.presentation.components.dayLabelText
import eu.kanade.presentation.components.timeText
import eu.kanade.presentation.components.weekdayInitialText
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import mihon.domain.calendar.DAYS_PER_WEEK
import mihon.domain.calendar.dayLabel
import mihon.domain.upcoming.anime.model.UpcomingAnime
import mihon.feature.upcoming.anime.airingTimeOn
import mihon.feature.upcoming.components.WeekDayCell
import tachiyomi.domain.entries.anime.model.asAnimeCover
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/**
 * The next seven days with the episodes of the library expected on them. Tapping a day brings its first one into view.
 */
@Composable
internal fun HomeCalendar(
    items: List<UpcomingAnime>,
    onClick: (UpcomingAnime) -> Unit,
) {
    val today = rememberToday()
    val events = remember(items) { items.groupingBy { it.releaseDate }.eachCount() }
    var selectedDay by remember { mutableStateOf<LocalDate?>(null) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        WeekCard(
            today = today,
            selectedDay = selectedDay,
            counts = events,
            onClickDay = { date ->
                selectedDay = date
                val index = items.indexOfFirst { it.releaseDate == date }
                if (index >= 0) scope.launch { listState.animateScrollToItem(index) }
            },
        )
        LazyRow(
            state = listState,
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(items = items, key = { "${it.anime.id}_${it.releaseDate}" }) { item ->
                ArtworkCard(
                    artwork = item.anime.asAnimeCover(),
                    title = item.anime.title,
                    subtitle = releaseLabel(item, today),
                    onClick = { onClick(item) },
                    modifier = Modifier.size(width = 220.dp, height = 124.dp),
                    badge = {},
                )
            }
        }
    }
}

/** The seven days from [today] on, each with how many episodes air on it. */
@Composable
internal fun WeekCard(
    today: LocalDate,
    selectedDay: LocalDate?,
    counts: Map<LocalDate, Int>,
    onClickDay: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val days = remember(today) { List(DAYS_PER_WEEK) { today.plus(it, DateTimeUnit.DAY) } }
    Row(
        modifier = modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(24.dp))
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        days.forEach { date ->
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = weekdayInitialText(date),
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                WeekDayCell(
                    date = date,
                    isToday = date == today,
                    isPast = false,
                    isSelected = date == selectedDay,
                    releaseCount = counts[date] ?: 0,
                    onClick = { onClickDay(date) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/** "Today • 18:30 • Episode 13". Without an airing time the day is only a guess, and says so. */
@Composable
private fun releaseLabel(item: UpcomingAnime, today: LocalDate): String {
    val day = dayLabelText(dayLabel(item.releaseDate, today), DayLabelStyle.Short)
    val time = item.anime.airingTimeOn(item.releaseDate)?.let { timeText(it) }
        ?: stringResource(TLMR.strings.home_expected)
    val episode = item.episodeNumber?.let { stringResource(AYMR.strings.display_mode_episode, it.toString()) }
    return listOfNotNull(day, time, episode).joinToString(" • ")
}
