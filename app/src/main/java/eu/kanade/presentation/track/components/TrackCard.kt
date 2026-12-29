package eu.kanade.presentation.track.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.track.manga.TrackInfoItemMenu
import eu.kanade.tachiyomi.data.track.Tracker
import eu.kanade.tachiyomi.util.system.copyToClipboard
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.VisibilityOff
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.accent

/** What can be shown and changed about a title on a tracker. A click that is null hides its field. */
internal data class TrackDetails(
    val status: String,
    val onStatusClick: () -> Unit,
    val progressLabel: String,
    val progress: Int,
    val total: Long,
    val onProgressClick: () -> Unit,
    val onProgressChange: (Int) -> Unit,
    val score: String?,
    val onScoreClick: (() -> Unit)?,
    val startDate: String?,
    val onStartDateClick: (() -> Unit)?,
    val endDate: String?,
    val onEndDateClick: (() -> Unit)?,
)

/** A title on a tracker. Without [details] it only says that it's there. */
@Composable
internal fun TrackCard(
    tracker: Tracker,
    title: String,
    details: TrackDetails?,
    private: Boolean,
    onNewSearch: () -> Unit,
    onOpenInBrowser: () -> Unit,
    onRemoved: () -> Unit,
    onCopyLink: () -> Unit,
    onTogglePrivate: (() -> Unit)?,
) {
    val context = LocalContext.current
    Surface(shape = CardShape, color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(
            modifier = Modifier.padding(start = 14.dp, top = 12.dp, end = 14.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PrivateBadge(private = private) {
                    TrackLogoIcon(
                        tracker = tracker,
                        onClick = onOpenInBrowser,
                        onLongClick = onCopyLink,
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 8.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .combinedClickable(
                            onClick = onNewSearch,
                            onLongClick = { context.copyToClipboard(title, title) },
                        )
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = tracker.name,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.accent,
                    )
                    Text(
                        text = title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                TrackInfoItemMenu(
                    onOpenInBrowser = onOpenInBrowser,
                    onRemoved = onRemoved,
                    onCopyLink = onCopyLink,
                    private = private,
                    onTogglePrivate = onTogglePrivate,
                )
            }
            if (details != null) TrackDetailFields(details)
        }
    }
}

@Composable
private fun TrackDetailFields(details: TrackDetails) {
    TrackProgress(details)
    TileRow {
        TrackTile(
            label = stringResource(MR.strings.track_status),
            value = details.status,
            onClick = details.onStatusClick,
        )
        if (details.onScoreClick != null) {
            TrackTile(
                label = stringResource(MR.strings.score),
                value = details.score,
                onClick = details.onScoreClick,
            )
        }
    }
    if (details.onStartDateClick != null && details.onEndDateClick != null) {
        TileRow {
            TrackTile(
                label = stringResource(MR.strings.track_started_reading_date),
                value = details.startDate,
                onClick = details.onStartDateClick,
            )
            TrackTile(
                label = stringResource(MR.strings.track_finished_reading_date),
                value = details.endDate,
                onClick = details.onEndDateClick,
            )
        }
    }
}

@Composable
private fun TrackProgress(details: TrackDetails) {
    // Shown at once, as the tracker takes a moment to save it
    var progress by remember(details.progress) { mutableIntStateOf(details.progress) }
    val change = { offset: Int ->
        progress += offset
        details.onProgressChange(progress)
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(MaterialTheme.shapes.medium)
                .clickable(onClick = details.onProgressClick)
                .padding(4.dp),
        ) {
            Text(
                text = details.progressLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = if (details.total > 0) "$progress / ${details.total}" else "$progress",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        }
        FilledTonalIconButton(onClick = { change(-1) }, enabled = progress > 0) {
            Icon(
                imageVector = Icons.Outlined.Remove,
                contentDescription = stringResource(TLMR.strings.tracking_one_less),
            )
        }
        FilledTonalIconButton(
            onClick = { change(1) },
            enabled = details.total <= 0 || progress < details.total,
        ) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = stringResource(TLMR.strings.tracking_one_more),
            )
        }
    }
    if (details.total > 0) {
        LinearProgressIndicator(
            progress = { (progress.toFloat() / details.total).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp),
            drawStopIndicator = {},
        )
    }
}

@Composable
private fun TileRow(content: @Composable RowScope.() -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), content = content)
}

@Composable
private fun RowScope.TrackTile(label: String, value: String?, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = Modifier.weight(1f),
        shape = MaterialTheme.shapes.large,
        color = colors.surfaceContainerHighest,
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value ?: stringResource(TLMR.strings.tracking_not_set),
                style = MaterialTheme.typography.titleSmall,
                color = if (value == null) colors.onSurfaceVariant else colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PrivateBadge(private: Boolean, content: @Composable () -> Unit) {
    BadgedBox(
        badge = {
            if (private) {
                Badge(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.absoluteOffset(x = (-5).dp),
                ) {
                    Icon(
                        imageVector = MaterialSymbols.Rounded.VisibilityOff,
                        contentDescription = stringResource(MR.strings.tracked_privately),
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        },
        content = { content() },
    )
}

/** A tracker the title isn't on yet. */
@Composable
internal fun EmptyTrackCard(tracker: Tracker, onNewSearch: () -> Unit) {
    Surface(shape = CardShape, color = MaterialTheme.colorScheme.surfaceContainer) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TrackLogoIcon(tracker)
            Text(
                text = tracker.name,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 14.dp),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            FilledTonalButton(onClick = onNewSearch) {
                Text(text = stringResource(MR.strings.add_tracking))
            }
        }
    }
}

private val CardShape = RoundedCornerShape(26.dp)
