package eu.kanade.tachiyomi.ui.player.controls.components.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.presentation.more.settings.widget.groupedRowPadding
import eu.kanade.presentation.more.settings.widget.groupedRowShape
import eu.kanade.presentation.player.components.PlayerSheet
import eu.kanade.presentation.util.formatEpisodeNumber
import eu.kanade.tachiyomi.data.database.models.anime.Episode
import eu.kanade.tachiyomi.util.lang.toLocalDate
import eu.kanade.tachiyomi.util.lang.toRelativeString
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.VerticalFastScroller
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.accent
import java.time.format.DateTimeFormatter

/** The episodes with the newest first, opened at the one that plays. */
@Composable
fun EpisodeListSheet(
    displayMode: Long?,
    currentEpisodeIndex: Int,
    episodeList: List<Episode>,
    dateRelativeTime: Boolean,
    dateFormat: DateTimeFormatter,
    onBookmarkClicked: (Long?, Boolean) -> Unit,
    onFillermarkClicked: (Long?, Boolean) -> Unit,
    onEpisodeClicked: (Long?) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val context = LocalContext.current
    val currentId = episodeList.getOrNull(currentEpisodeIndex)?.id
    val episodes = remember(episodeList) { episodeList.reversed() }
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = (episodes.indexOfFirst { it.id == currentId } - 1).coerceAtLeast(0),
    )
    var isClosing by remember { mutableStateOf(false) }

    PlayerSheet(onDismissRequest = onDismissRequest, dismissEvent = isClosing) {
        Column {
            TrackSheetTitle(title = stringResource(AYMR.strings.episodes)) {
                SheetIconButton(
                    icon = Icons.Default.Close,
                    label = stringResource(MR.strings.action_close),
                    onClick = { isClosing = true },
                )
            }
            VerticalFastScroller(listState = listState) {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(bottom = MaterialTheme.padding.medium),
                ) {
                    itemsIndexed(
                        items = episodes,
                        key = { _, episode -> "episode-${episode.id}" },
                        contentType = { _, _ -> "episode" },
                    ) { index, episode ->
                        val date = (episode.date_upload_override.takeIf { it > 0L } ?: episode.date_upload)
                            .takeIf { it > 0L }
                            ?.toLocalDate()
                            ?.toRelativeString(context, dateRelativeTime, dateFormat)
                        EpisodeRow(
                            episode = episode,
                            title = if (displayMode == Anime.EPISODE_DISPLAY_NUMBER) {
                                stringResource(
                                    AYMR.strings.display_mode_episode,
                                    formatEpisodeNumber(episode.episode_number.toDouble()),
                                )
                            } else {
                                episode.name
                            },
                            date = date,
                            isCurrent = episode.id == currentId,
                            shape = groupedRowShape(isFirst = index == 0, isLast = index == episodes.lastIndex),
                            onBookmarkClicked = onBookmarkClicked,
                            onFillermarkClicked = onFillermarkClicked,
                            onClick = { onEpisodeClicked(episode.id) },
                        )
                    }
                }
            }
        }
    }
}

/** A tap plays the episode, and holding it marks it as filler. */
@Composable
private fun EpisodeRow(
    episode: Episode,
    title: String,
    date: String?,
    isCurrent: Boolean,
    shape: Shape,
    onBookmarkClicked: (Long?, Boolean) -> Unit,
    onFillermarkClicked: (Long?, Boolean) -> Unit,
    onClick: () -> Unit,
) {
    var isBookmarked by remember(episode) { mutableStateOf(episode.bookmark) }
    var isFiller by remember(episode) { mutableStateOf(episode.fillermark) }
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier
            .groupedRowPadding()
            .fillMaxWidth(),
        shape = shape,
        color = if (isCurrent) colors.primaryContainer else colors.surfaceContainerHighest,
        contentColor = if (isCurrent) colors.onPrimaryContainer else colors.onSurface,
    ) {
        Row(
            modifier = Modifier
                .semantics { selected = isCurrent }
                .combinedClickable(
                    onLongClickLabel = stringResource(
                        if (isFiller) {
                            AYMR.strings.action_remove_fillermark_episode
                        } else {
                            AYMR.strings.action_fillermark_episode
                        },
                    ),
                    onLongClick = {
                        isFiller = !isFiller
                        episode.fillermark = isFiller
                        onFillermarkClicked(episode.id, isFiller)
                    },
                    onClick = onClick,
                )
                .heightIn(min = 52.dp)
                .padding(start = 12.dp, end = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            EpisodeBadge(episode = episode, isCurrent = isCurrent)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 7.dp)
                    .alpha(if (episode.seen && !isCurrent) SEEN_ALPHA else 1f),
            ) {
                Text(
                    text = title,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium,
                )
                EpisodeDetails(
                    text = listOfNotNull(
                        stringResource(TLMR.strings.cast_queue_now_playing).takeIf { isCurrent },
                        date,
                        episode.scanlator?.takeIf { it.isNotBlank() },
                    ).joinToString(" · "),
                    isFiller = isFiller,
                )
                val progress = episode.watchProgress()
                if (progress != null && (isCurrent || !episode.seen)) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .padding(top = 5.dp)
                            .fillMaxWidth()
                            .height(3.dp),
                        color = colors.accent,
                        trackColor = LocalContentColor.current.copy(alpha = 0.15f),
                        drawStopIndicator = {},
                    )
                }
            }
            IconButton(
                onClick = {
                    isBookmarked = !isBookmarked
                    episode.bookmark = isBookmarked
                    onBookmarkClicked(episode.id, isBookmarked)
                },
            ) {
                Icon(
                    imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = stringResource(
                        if (isBookmarked) {
                            AYMR.strings.action_remove_bookmark_episode
                        } else {
                            AYMR.strings.action_bookmark_episode
                        },
                    ),
                    modifier = Modifier.size(20.dp),
                    tint = if (isBookmarked) colors.accent else LocalContentColor.current.copy(alpha = 0.6f),
                )
            }
        }
    }
}

/** A play sign for the episode that plays, a tick for a seen one, and the number of the others. */
@Composable
private fun EpisodeBadge(episode: Episode, isCurrent: Boolean) {
    val colors = MaterialTheme.colorScheme
    val contentColor = if (isCurrent) colors.onPrimary else colors.onSurfaceVariant
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(if (isCurrent) colors.primary else colors.surfaceContainerLow),
        contentAlignment = Alignment.Center,
    ) {
        when {
            isCurrent -> Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = contentColor,
            )

            episode.seen -> Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = stringResource(AYMR.strings.history_seen),
                modifier = Modifier.size(18.dp),
                tint = contentColor,
            )

            episode.episode_number >= 0f -> Text(
                text = formatEpisodeNumber(episode.episode_number.toDouble()),
                modifier = Modifier.padding(horizontal = 4.dp),
                color = contentColor,
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = 7.sp, maxFontSize = 13.sp),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
private fun EpisodeDetails(text: String, isFiller: Boolean) {
    if (text.isEmpty() && !isFiller) return
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            modifier = Modifier.weight(1f, fill = false),
            color = LocalContentColor.current.copy(alpha = 0.7f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodySmall,
        )
        if (isFiller) {
            Text(
                text = stringResource(AYMR.strings.filler),
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.tertiaryContainer)
                    .padding(horizontal = 8.dp, vertical = 1.dp),
                color = MaterialTheme.colorScheme.onTertiaryContainer,
                maxLines = 1,
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}

private fun Episode.watchProgress(): Float? {
    if (last_second_seen <= 0L || total_seconds <= 0L) return null
    return (last_second_seen.toFloat() / total_seconds).coerceIn(0f, 1f)
}

private const val SEEN_ALPHA = 0.6f
