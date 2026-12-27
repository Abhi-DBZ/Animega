package eu.kanade.presentation.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.domain.history.HistoryEntry
import eu.kanade.domain.history.HistoryMedia
import eu.kanade.presentation.entries.components.ItemCover
import eu.kanade.presentation.history.continueActionLabel
import eu.kanade.presentation.history.itemLabel
import eu.kanade.presentation.history.progressLabel
import eu.kanade.tachiyomi.ui.home.HomeFeedScreenModel
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
internal fun HomeSectionHeader(title: String) {
    Text(
        text = title,
        modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 12.dp),
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
    )
}

/**
 * One title to continue with. The card resumes it, its cover opens the title's page.
 */
@Composable
internal fun ContinueRow(
    media: HistoryMedia,
    entry: HistoryEntry,
    onResume: () -> Unit,
    onOpenTitle: () -> Unit,
) {
    Surface(
        onClick = onResume,
        modifier = Modifier
            .padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
            .fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            ItemCover.Square(
                data = entry.coverData,
                modifier = Modifier.size(68.dp),
                contentDescription = entry.title,
                shape = RoundedCornerShape(18.dp),
                onClick = onOpenTitle,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = listOfNotNull(
                        media.itemLabel(entry),
                        entry.progress?.let { media.progressLabel(it) },
                    ).joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                entry.progress?.fraction?.let { fraction ->
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { fraction },
                        modifier = Modifier.fillMaxWidth(),
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        drawStopIndicator = {},
                    )
                }
            }
            val isAnime = media == HistoryMedia.Anime
            Surface(
                modifier = Modifier.padding(end = 6.dp),
                shape = if (isAnime) RoundedCornerShape(15.dp) else CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
                Icon(
                    imageVector = if (isAnime) Icons.Default.PlayArrow else Icons.Default.Book,
                    contentDescription = media.continueActionLabel(),
                    modifier = Modifier
                        .padding(10.dp)
                        .size(24.dp),
                )
            }
        }
    }
}

/**
 * Covers of the titles with something new, side by side.
 */
@Composable
internal fun NewEntriesRow(
    entries: List<HomeFeedScreenModel.NewEntry>,
    onClick: (HomeFeedScreenModel.NewEntry) -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(items = entries, key = { it.titleId }) { entry ->
            Column(
                modifier = Modifier
                    .width(116.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .clickable { onClick(entry) }
                    .padding(bottom = 4.dp),
            ) {
                ItemCover.Book(
                    data = entry.coverData,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (entry.count == 1) {
                        entry.itemName
                    } else {
                        stringResource(TLMR.strings.home_new_count, entry.count)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
