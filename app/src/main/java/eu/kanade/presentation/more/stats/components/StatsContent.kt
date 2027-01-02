package eu.kanade.presentation.more.stats.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.entries.components.ItemCover
import eu.kanade.presentation.more.profile.ProfileTile
import eu.kanade.presentation.more.settings.widget.PreferenceCard
import eu.kanade.presentation.more.settings.widget.PrefsHorizontalPadding
import eu.kanade.presentation.more.settings.widget.groupedRowShape
import eu.kanade.presentation.more.stats.data.StatsData
import eu.kanade.presentation.util.toDurationString
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.accent
import tachiyomi.presentation.core.util.plus
import java.time.format.TextStyle
import java.util.Locale
import kotlin.time.DurationUnit
import kotlin.time.toDuration

/** The numbers of the statistics page, which is the same for anime and manga. */
internal data class StatsNumbers(
    val durationMillis: Long,
    val titles: Int,
    val startedTitles: Int,
    val completedTitles: Int,
    val globalUpdateTitles: Int,
    val localTitles: Int,
    val items: Int,
    val finishedItems: Int,
    val downloadedItems: Int,
    val trackers: StatsData.Trackers,
    val week: List<StatsData.Day>,
    val topTitles: List<StatsData.TopTitle>,
)

/** What the page calls its numbers. An item is an episode or a chapter. */
internal data class StatsLabels(
    val duration: String,
    val items: String,
    val finishedItems: String,
    val week: String,
    val topTitles: String,
)

@Composable
internal fun StatsContent(
    numbers: StatsNumbers,
    labels: StatsLabels,
    contentPadding: PaddingValues,
    onClickTitle: (Long) -> Unit,
) {
    LazyColumn(
        contentPadding = contentPadding + PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item { DurationCard(durationMillis = numbers.durationMillis, label = labels.duration) }
        if (numbers.week.any { it.count > 0 }) {
            item { WeekCard(days = numbers.week, label = labels.week) }
        }
        if (numbers.topTitles.isNotEmpty()) {
            item { TopTitles(titles = numbers.topTitles, label = labels.topTitles, onClick = onClickTitle) }
        }
        item {
            TileRow {
                ProfileTile(value = numbers.titles.toString(), label = stringResource(MR.strings.in_library))
                ProfileTile(value = numbers.startedTitles.toString(), label = stringResource(MR.strings.label_started))
                ProfileTile(value = numbers.completedTitles.toString(), label = stringResource(MR.strings.completed))
            }
        }
        item { ItemsCard(numbers = numbers, labels = labels) }
        item {
            StatsHeading(text = stringResource(MR.strings.label_tracker_section))
            TrackerTiles(numbers.trackers)
        }
        item {
            StatsHeading(text = stringResource(MR.strings.label_titles_section))
            NumberRow(
                label = stringResource(MR.strings.label_titles_in_global_update),
                value = numbers.globalUpdateTitles,
                isFirst = true,
            )
            NumberRow(
                label = stringResource(MR.strings.label_local),
                value = numbers.localTitles,
                isFirst = false,
            )
        }
    }
}

@Composable
private fun DurationCard(durationMillis: Long, label: String) {
    val context = LocalContext.current
    val none = stringResource(MR.strings.none)
    val duration = remember(durationMillis, none) {
        durationMillis
            .toDuration(DurationUnit.MILLISECONDS)
            .toDurationString(context, fallback = none)
    }
    Surface(
        modifier = Modifier
            .padding(start = PrefsHorizontalPadding, top = 8.dp, end = PrefsHorizontalPadding)
            .fillMaxWidth(),
        shape = CardShape,
        color = MaterialTheme.colorScheme.primary,
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 22.dp)) {
            Text(text = label, style = MaterialTheme.typography.titleSmall)
            Text(
                text = duration,
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

/** A bar for each of the last seven days, the highest in the main colour. */
@Composable
private fun WeekCard(days: List<StatsData.Day>, label: String) {
    val highest = days.maxOf { it.count }
    Surface(
        modifier = Modifier
            .padding(horizontal = PrefsHorizontalPadding)
            .fillMaxWidth(),
        shape = CardShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = label,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = days.sumOf { it.count }.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.accent,
                    fontWeight = FontWeight.Bold,
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                days.forEach { day -> DayBar(day = day, highest = highest, modifier = Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun DayBar(day: StatsData.Day, highest: Int, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier.semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = day.count.toString(),
            style = MaterialTheme.typography.labelMedium,
            color = if (day.count > 0) colors.onSurface else colors.onSurfaceVariant,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height((BarHeight * day.count / highest.coerceAtLeast(1)).coerceAtLeast(4.dp))
                .background(
                    color = if (day.count == highest) colors.primary else colors.surfaceContainerHighest,
                    shape = RoundedCornerShape(8.dp),
                ),
        )
        Text(
            text = day.date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun TopTitles(titles: List<StatsData.TopTitle>, label: String, onClick: (Long) -> Unit) {
    StatsHeading(text = label)
    titles.forEachIndexed { index, title ->
        PreferenceCard(shape = groupedRowShape(isFirst = index == 0, isLast = index == titles.lastIndex)) {
            Row(
                modifier = Modifier
                    .clickable { onClick(title.id) }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ItemCover.Book(
                    data = title.cover,
                    modifier = Modifier.width(38.dp),
                    shape = RoundedCornerShape(10.dp),
                )
                Text(
                    text = title.title,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = title.count.toString(),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ItemsCard(numbers: StatsNumbers, labels: StatsLabels) {
    val progress = if (numbers.items > 0) {
        (numbers.finishedItems.toFloat() / numbers.items).coerceIn(0f, 1f)
    } else {
        0f
    }
    Surface(
        modifier = Modifier
            .padding(horizontal = PrefsHorizontalPadding)
            .fillMaxWidth(),
        shape = CardShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = labels.items,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "${(progress * 100).toInt()}%",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.accent,
                    fontWeight = FontWeight.Bold,
                )
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp),
            )
            Row {
                ItemsNumber(numbers.finishedItems, labels.finishedItems, Modifier.weight(1f))
                ItemsNumber(numbers.items, stringResource(MR.strings.label_total_chapters), Modifier.weight(1f))
                ItemsNumber(numbers.downloadedItems, stringResource(MR.strings.label_downloaded), Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ItemsNumber(value: Int, label: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun TrackerTiles(trackers: StatsData.Trackers) {
    val notApplicable = stringResource(MR.strings.not_applicable)
    val meanScore = remember(trackers, notApplicable) {
        if (trackers.trackedTitleCount > 0 && !trackers.meanScore.isNaN()) {
            // All other numbers are localized in English
            "%.2f ★".format(Locale.ENGLISH, trackers.meanScore)
        } else {
            notApplicable
        }
    }
    TileRow {
        ProfileTile(
            value = trackers.trackedTitleCount.toString(),
            label = stringResource(MR.strings.label_tracked_titles),
        )
        ProfileTile(value = meanScore, label = stringResource(MR.strings.label_mean_score))
        ProfileTile(value = trackers.trackerCount.toString(), label = stringResource(MR.strings.label_used))
    }
}

@Composable
private fun TileRow(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier.padding(horizontal = PrefsHorizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

@Composable
private fun NumberRow(label: String, value: Int, isFirst: Boolean) {
    PreferenceCard(shape = groupedRowShape(isFirst = isFirst, isLast = !isFirst)) {
        Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)) {
            Text(text = label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun StatsHeading(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(start = PrefsHorizontalPadding + 4.dp, top = 10.dp, bottom = 8.dp),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.accent,
    )
}

private val CardShape = RoundedCornerShape(26.dp)
private val BarHeight = 84.dp
