package eu.kanade.presentation.home

import android.text.format.DateUtils
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.domain.history.HistoryMedia
import eu.kanade.presentation.components.aniListCoverTitle
import eu.kanade.presentation.components.coverDeparture
import eu.kanade.presentation.components.departingCover
import eu.kanade.presentation.components.libraryCoverTitle
import eu.kanade.presentation.components.timeText
import eu.kanade.presentation.entries.components.ItemCover
import eu.kanade.tachiyomi.ui.home.AiringItem
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.accent
import kotlin.time.Instant

/**
 * One episode of a calendar.
 *
 * @param coverTitle what the page it opens knows the cover by.
 * @param episode null if only the day is known.
 * @param airingAt null if only the day is known.
 * @param onClickReminder null if there can't be a reminder for it.
 */
@Composable
internal fun AiringRow(
    place: String,
    coverTitle: String,
    cover: Any?,
    title: String,
    episode: Int?,
    airingAt: Instant?,
    now: Instant,
    isToday: Boolean,
    isInLibrary: Boolean,
    isReminded: Boolean,
    onClick: () -> Unit,
    onClickReminder: (() -> Unit)?,
) {
    val isOut = airingAt != null && airingAt <= now
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .coverDeparture(place, coverTitle, cover)
            .clickable(onClick = onClick)
            .padding(start = 8.dp, top = 8.dp, end = 4.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ItemCover.Book(
            data = cover,
            modifier = Modifier
                .departingCover(place, coverTitle)
                .width(44.dp),
            shape = RoundedCornerShape(12.dp),
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = if (isOut) colors.onSurfaceVariant else colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = listOfNotNull(
                    episode?.let { stringResource(AYMR.strings.display_mode_episode, it.toString()) },
                    when {
                        airingAt == null -> null
                        isOut -> stringResource(TLMR.strings.airing_week_out_now)
                        isToday -> relativeTime(airingAt, now)
                        else -> null
                    },
                ).joinToString(" • "),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (isInLibrary) {
                Text(
                    text = stringResource(TLMR.strings.title_search_in_library),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.accent,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Text(
            text = airingAt?.let { timeText(it.toLocalDateTime(TimeZone.currentSystemDefault()).time) }
                ?: stringResource(TLMR.strings.home_expected),
            style = MaterialTheme.typography.labelLarge,
            color = if (isOut || airingAt == null) colors.onSurfaceVariant else colors.accent,
        )
        if (isOut || onClickReminder == null) {
            // As wide as the bell, so the times stay below each other
            Spacer(modifier = Modifier.size(48.dp))
        } else {
            IconButton(onClick = onClickReminder) {
                Icon(
                    imageVector = if (isReminded) {
                        Icons.Filled.NotificationsActive
                    } else {
                        Icons.Outlined.NotificationsNone
                    },
                    contentDescription = stringResource(
                        if (isReminded) TLMR.strings.reminder_added else TLMR.strings.reminder_add,
                    ),
                    modifier = Modifier.size(20.dp),
                    tint = if (isReminded) colors.accent else colors.onSurfaceVariant,
                )
            }
        }
    }
}

/** What the page about it knows its cover by: the one of the library, or else the one of AniList. */
internal val AiringItem.coverTitle: String
    get() = libraryId?.let { libraryCoverTitle(HistoryMedia.Anime, it) } ?: aniListCoverTitle(episode.media.id)

/** "In 2 hours" */
private fun relativeTime(time: Instant, now: Instant): String {
    return DateUtils.getRelativeTimeSpanString(
        time.toEpochMilliseconds(),
        now.toEpochMilliseconds(),
        DateUtils.MINUTE_IN_MILLIS,
    ).toString()
}
