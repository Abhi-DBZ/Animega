package eu.kanade.presentation.history.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.domain.history.HistoryMedia
import eu.kanade.domain.history.HistoryRow
import eu.kanade.presentation.components.AdaptiveSheet
import eu.kanade.presentation.components.SheetAction
import eu.kanade.presentation.components.SheetItemHeader
import eu.kanade.presentation.entries.components.ItemCover
import eu.kanade.presentation.history.HistoryActions
import eu.kanade.presentation.history.itemLabel
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource
import java.time.format.DateTimeFormatter

/** Secondary actions of a row: add to library, open the entry, and the two ways to remove history. */
@Composable
fun HistoryRowSheet(
    row: HistoryRow,
    media: HistoryMedia,
    timeFormatter: DateTimeFormatter,
    actions: HistoryActions,
    onDismissRequest: () -> Unit,
) {
    val entry = row.latest

    AdaptiveSheet(onDismissRequest = onDismissRequest) {
        Column(modifier = Modifier.padding(vertical = MaterialTheme.padding.small)) {
            SheetItemHeader(
                title = entry.title,
                subtitle = supportingLine(
                    media.itemLabel(entry),
                    rememberViewedTime(entry, timeFormatter),
                    media.progressText(entry),
                ),
            ) {
                ItemCover.Book(
                    data = entry.coverData,
                    modifier = Modifier.width(44.dp),
                    shape = MaterialTheme.shapes.small,
                )
            }

            actions.onCast?.let { onCast ->
                SheetAction(Icons.Default.Cast, stringResource(TLMR.strings.action_cast)) {
                    onCast(entry)
                    onDismissRequest()
                }
            }
            if (row.unseenItemIds.isNotEmpty()) {
                SheetAction(Icons.Outlined.DoneAll, markSeenLabel(media)) {
                    actions.onMarkSeen(entry.titleId, row.unseenItemIds)
                    onDismissRequest()
                }
            }
            SheetAction(Icons.Outlined.Info, stringResource(MR.strings.history_open_details)) {
                actions.onClickCover(entry)
                onDismissRequest()
            }
            if (!entry.isInLibrary) {
                SheetAction(Icons.Outlined.FavoriteBorder, stringResource(MR.strings.add_to_library)) {
                    actions.onClickFavorite(entry)
                    onDismissRequest()
                }
            }
            SheetAction(Icons.Outlined.Delete, stringResource(MR.strings.history_remove_entry)) {
                actions.onRemove(row.entryIds)
                onDismissRequest()
            }
            SheetAction(Icons.Outlined.DeleteSweep, stringResource(MR.strings.history_remove_all_of_title)) {
                actions.onRemoveTitle(entry.titleId)
                onDismissRequest()
            }
        }
    }
}

@Composable
private fun markSeenLabel(media: HistoryMedia): String = when (media) {
    HistoryMedia.Anime -> stringResource(AYMR.strings.action_mark_as_seen)
    HistoryMedia.Manga -> stringResource(MR.strings.action_mark_as_read)
}
