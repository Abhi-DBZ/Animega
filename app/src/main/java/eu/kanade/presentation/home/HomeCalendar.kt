package eu.kanade.presentation.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import eu.kanade.domain.history.HistoryMedia
import eu.kanade.presentation.components.libraryCoverTitle
import eu.kanade.presentation.components.weekdayInitialText
import eu.kanade.presentation.history.components.card.HistoryEpisodesToggle
import eu.kanade.presentation.updates.components.rememberNow
import eu.kanade.tachiyomi.data.anilist.AiringEpisode
import eu.kanade.tachiyomi.data.reminder.toReminder
import eu.kanade.tachiyomi.ui.home.AiringItem
import eu.kanade.tachiyomi.ui.home.HomeFeedScreenModel.FromAniList
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import mihon.app.di.appGraph
import mihon.domain.calendar.DAYS_PER_WEEK
import mihon.domain.upcoming.anime.model.UpcomingAnime
import mihon.feature.upcoming.anime.airingTimeOn
import mihon.feature.upcoming.components.WeekDayCell
import tachiyomi.domain.entries.anime.model.asAnimeCover
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import kotlin.time.Instant

private const val COLLAPSED_EPISODES = 2
private const val CALENDAR_PLACE = "homeCalendar"

/**
 * The next seven days and what comes out on one of them, everything on AniList or only what's in the library.
 *
 * @param onShowDay gets the day the calendar starts with, at first and when a new one starts.
 * @param onOpenAnime gets the id in the library, or else what airs.
 */
@Composable
internal fun HomeCalendar(
    airingWeek: FromAniList<List<AiringItem>>,
    upcoming: List<UpcomingAnime>,
    onlyLibrary: Boolean,
    onChangeOnlyLibrary: (Boolean) -> Unit,
    onRetry: () -> Unit,
    onShowDay: (LocalDate) -> Unit,
    onOpenAnime: (libraryId: Long?, episode: AiringEpisode?) -> Unit,
) {
    val now = rememberNow()
    val today = remember(now) { now.toLocalDateTime(TimeZone.currentSystemDefault()).date }
    val currentOnShowDay by rememberUpdatedState(onShowDay)
    LaunchedEffect(today) { currentOnShowDay(today) }
    var chosenDay by rememberSaveable { mutableStateOf<String?>(null) }
    val day = chosenDay?.let { LocalDate.parse(it) }?.takeIf { it >= today } ?: today

    val week = airingWeek.data.orEmpty()
    val episodes = remember(week, upcoming, onlyLibrary) {
        if (onlyLibrary) upcoming.map { it.toCalendarEpisode(week) } else week.map { it.toCalendarEpisode() }
    }
    val dayEpisodes = remember(episodes, day) { episodes.filter { it.day == day } }
    var isExpanded by rememberSaveable(day.toString(), onlyLibrary) { mutableStateOf(false) }
    val shown = remember(dayEpisodes, isExpanded, now) {
        if (isExpanded) dayEpisodes else dayEpisodes.mostUseful(now)
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = !onlyLibrary,
                onClick = { onChangeOnlyLibrary(false) },
                label = { Text(text = stringResource(MR.strings.all)) },
            )
            FilterChip(
                selected = onlyLibrary,
                onClick = { onChangeOnlyLibrary(true) },
                label = { Text(text = stringResource(TLMR.strings.title_search_in_library)) },
            )
        }
        Column(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(bottom = 8.dp),
        ) {
            WeekDays(
                today = today,
                selectedDay = day,
                counts = remember(episodes) { episodes.groupingBy { it.day }.eachCount() },
                onClickDay = { chosenDay = it.toString() },
                modifier = Modifier.padding(12.dp),
            )
            when {
                shown.isNotEmpty() -> {
                    DayEpisodes(shown, now, isToday = day == today, onOpenAnime = onOpenAnime)
                    if (dayEpisodes.size > COLLAPSED_EPISODES) {
                        HistoryEpisodesToggle(
                            expanded = isExpanded,
                            hiddenCount = dayEpisodes.size - COLLAPSED_EPISODES,
                            onToggle = { isExpanded = !isExpanded },
                        )
                    }
                }

                !onlyLibrary && airingWeek.isLoading -> repeat(COLLAPSED_EPISODES) { EpisodeSkeleton() }

                !onlyLibrary && airingWeek.data == null -> {
                    CalendarMessage(text = stringResource(TLMR.strings.title_search_failed)) {
                        FilledTonalButton(onClick = onRetry) { Text(text = stringResource(MR.strings.action_retry)) }
                    }
                }

                else -> CalendarMessage(
                    text = stringResource(
                        if (onlyLibrary) TLMR.strings.home_day_empty_library else TLMR.strings.home_day_empty,
                    ),
                )
            }
        }
    }
}

@Composable
private fun DayEpisodes(
    episodes: List<CalendarEpisode>,
    now: Instant,
    isToday: Boolean,
    onOpenAnime: (libraryId: Long?, episode: AiringEpisode?) -> Unit,
) {
    val context = LocalContext.current
    val reminders by remember { context.appGraph.airingReminders.changes() }.collectAsState(emptyList())
    val toggleReminder = rememberReminderToggle()
    episodes.forEach { item ->
        val airing = item.airing
        AiringRow(
            place = CALENDAR_PLACE,
            coverTitle = item.coverTitle,
            cover = item.cover,
            title = item.title,
            episode = item.episode,
            airingAt = item.airingAt,
            now = now,
            isToday = isToday,
            isInLibrary = item.showsLibraryLabel,
            isReminded = airing != null &&
                reminders.any { it.mediaId == airing.media.id && it.episode == airing.episode },
            onClick = { onOpenAnime(item.libraryId, airing) },
            onClickReminder = airing?.let { { toggleReminder(it.toReminder()) } },
        )
    }
}

@Composable
private fun CalendarMessage(text: String, action: @Composable () -> Unit = {}) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        action()
    }
}

/** The seven days from [today] on in a card of their own, each with how many episodes air on it. */
@Composable
internal fun WeekCard(
    today: LocalDate,
    selectedDay: LocalDate?,
    counts: Map<LocalDate, Int>,
    onClickDay: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    WeekDays(
        today = today,
        selectedDay = selectedDay,
        counts = counts,
        onClickDay = onClickDay,
        modifier = modifier
            .padding(horizontal = 16.dp)
            .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(24.dp))
            .padding(12.dp),
    )
}

@Composable
private fun WeekDays(
    today: LocalDate,
    selectedDay: LocalDate?,
    counts: Map<LocalDate, Int>,
    onClickDay: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val days = remember(today) { List(DAYS_PER_WEEK) { today.plus(it, DateTimeUnit.DAY) } }
    Row(
        modifier = modifier.fillMaxWidth(),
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

/**
 * An episode on the calendar of Home.
 *
 * @property airingAt null if the day is only a guess.
 * @property airing null if AniList doesn't have it on that day, so nothing can remind of it.
 */
internal data class CalendarEpisode(
    val coverTitle: String,
    val cover: Any?,
    val title: String,
    val episode: Int?,
    val day: LocalDate,
    val airingAt: Instant?,
    val libraryId: Long?,
    val airing: AiringEpisode?,
    val showsLibraryLabel: Boolean,
)

private fun AiringItem.toCalendarEpisode() = CalendarEpisode(
    coverTitle = coverTitle,
    cover = episode.media.coverUrl,
    title = episode.media.title,
    episode = episode.episode,
    day = day,
    airingAt = Instant.fromEpochSeconds(episode.airingAt),
    libraryId = libraryId,
    airing = episode,
    showsLibraryLabel = libraryId != null,
)

private fun UpcomingAnime.toCalendarEpisode(week: List<AiringItem>): CalendarEpisode {
    val airing = week.firstOrNull { it.libraryId == anime.id && it.day == releaseDate }?.episode
    val airingAt = airing?.airingAt ?: anime.nextEpisodeAiringAt.takeIf { anime.airingTimeOn(releaseDate) != null }
    return CalendarEpisode(
        coverTitle = libraryCoverTitle(HistoryMedia.Anime, anime.id),
        cover = anime.asAnimeCover(),
        title = anime.title,
        episode = airing?.episode ?: episodeNumber,
        day = releaseDate,
        airingAt = airingAt?.let { Instant.fromEpochSeconds(it) },
        libraryId = anime.id,
        airing = airing,
        showsLibraryLabel = false,
    )
}

/** A few of the episodes of a day, starting with the next one. Fills up with the last ones that are out already. */
internal fun List<CalendarEpisode>.mostUseful(now: Instant): List<CalendarEpisode> {
    val next = indexOfFirst { it.airingAt == null || it.airingAt > now }.takeIf { it >= 0 } ?: size
    return drop(next.coerceAtMost((size - COLLAPSED_EPISODES).coerceAtLeast(0))).take(COLLAPSED_EPISODES)
}
