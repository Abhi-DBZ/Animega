package eu.kanade.presentation.more.profile

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.data.anilist.AniListUser
import eu.kanade.tachiyomi.data.anilist.activityWeeks
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.accent
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

/** What was watched and read in numbers, as AniList counts it. Volumes and scores only show once there are any. */
@Composable
internal fun ProfileNumbers(statistics: AniListUser.Statistics) {
    val (anime, manga) = statistics
    val volumes = manga.volumesRead.takeIf { it > 0 }?.toString()
    val animeScore = score(anime.meanScore)
    val mangaScore = score(manga.meanScore)
    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ProfileTile(anime.total.toString(), stringResource(AYMR.strings.label_anime))
            ProfileTile(anime.episodesWatched.toString(), stringResource(TLMR.strings.profile_episodes_watched))
            ProfileTile(watchedTime(anime.minutesWatched), stringResource(TLMR.strings.profile_time_watched))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ProfileTile(manga.total.toString(), stringResource(AYMR.strings.label_manga))
            ProfileTile(manga.chaptersRead.toString(), stringResource(TLMR.strings.profile_chapters_read))
            if (volumes != null) ProfileTile(volumes, stringResource(TLMR.strings.profile_volumes_read))
        }
        if (animeScore != null || mangaScore != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (animeScore != null) ProfileTile(animeScore, stringResource(TLMR.strings.profile_anime_score))
                if (mangaScore != null) ProfileTile(mangaScore, stringResource(TLMR.strings.profile_manga_score))
            }
        }
    }
}

private fun score(meanScore: Double): String? = meanScore.takeIf { it > 0 }?.let { "${it.roundToInt()}%" }

@Composable
private fun watchedTime(minutes: Long): String {
    val hours = minutes / 60
    return if (hours < 24) {
        stringResource(TLMR.strings.profile_hours, hours.toString())
    } else {
        stringResource(TLMR.strings.profile_days_hours, (hours / 24).toString(), (hours % 24).toString())
    }
}

/** How many titles have each status, anime next to manga. */
@Composable
internal fun ProfileLists(statistics: AniListUser.Statistics) {
    Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StatusCounts(
            title = stringResource(AYMR.strings.label_anime),
            currentLabel = stringResource(AYMR.strings.watching),
            list = statistics.anime,
        )
        StatusCounts(
            title = stringResource(AYMR.strings.label_manga),
            currentLabel = stringResource(MR.strings.reading),
            list = statistics.manga,
        )
    }
}

@Composable
private fun RowScope.StatusCounts(title: String, currentLabel: String, list: AniListUser.ListStatistics) {
    val rows = listOf(
        currentLabel to list.count("CURRENT", "REPEATING"),
        stringResource(MR.strings.completed) to list.count("COMPLETED"),
        stringResource(MR.strings.on_hold) to list.count("PAUSED"),
        stringResource(MR.strings.dropped) to list.count("DROPPED"),
        stringResource(TLMR.strings.profile_planned) to list.count("PLANNING"),
    )
    Surface(
        modifier = Modifier.weight(1f),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.accent,
            )
            rows.forEach { (label, count) ->
                Row {
                    Text(
                        text = label,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = count.toString(),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

/** One square for each day, brighter the more was watched and read on it. */
@Composable
internal fun ProfileActivity(activity: List<AniListUser.ActivityDay>) {
    val today = remember { LocalDate.now() }
    val weeks = remember(activity, today) { activityWeeks(activity, today.toEpochDay(), ACTIVITY_WEEKS) }
    val most = remember(weeks) { weeks.flatten().maxOf { it ?: 0 }.coerceAtLeast(1) }
    val activeDays = remember(weeks) { weeks.flatten().count { it != null && it > 0 } }
    val colors = MaterialTheme.colorScheme
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(TLMR.strings.profile_activity),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelLarge,
                color = colors.accent,
            )
            Text(
                text = stringResource(TLMR.strings.profile_active_days, activeDays.toString()),
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant,
            )
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(ACTIVITY_WEEKS / 7f),
        ) {
            val cell = size.width / ACTIVITY_WEEKS
            val gap = cell * 0.18f
            weeks.forEachIndexed { week, days ->
                days.forEachIndexed { day, amount ->
                    if (amount == null) return@forEachIndexed
                    drawRoundRect(
                        color = colors.activity(amount.toFloat() / most),
                        topLeft = Offset(week * cell + gap / 2, day * cell + gap / 2),
                        size = Size(cell - gap, cell - gap),
                        cornerRadius = CornerRadius(cell * 0.2f),
                    )
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            val month = remember { DateTimeFormatter.ofPattern("LLL yyyy") }
            listOf(today.minusWeeks(ACTIVITY_WEEKS - 1L).format(month), today.format(month)).forEach { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                )
            }
        }
        ActivityLegend()
    }
}

/** What the squares mean, from nothing done to the most. */
@Composable
private fun ActivityLegend() {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(TLMR.strings.profile_less),
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant,
        )
        listOf(0f, 0.01f, 0.5f, 1f).forEach { share ->
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(colors.activity(share), RoundedCornerShape(2.dp)),
            )
        }
        Text(
            text = stringResource(TLMR.strings.profile_more),
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant,
        )
    }
}

/** @param share how much was done compared to the busiest day. */
private fun ColorScheme.activity(share: Float): Color {
    return if (share == 0f) surfaceContainerHighest else primary.copy(alpha = 0.4f + 0.6f * share)
}

private const val ACTIVITY_WEEKS = 18
