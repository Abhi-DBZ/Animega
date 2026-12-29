package eu.kanade.presentation.download.library.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.download.library.components.DownloadCover
import eu.kanade.presentation.download.library.components.DownloadLibraryColors
import eu.kanade.presentation.download.library.components.downloadCountText
import eu.kanade.presentation.download.library.components.downloadSizeText
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedTitle
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.accent

/** A downloaded title as a cover with its size on it and its name below. */
@Composable
internal fun DownloadedTitleCard(
    title: DownloadedTitle,
    anime: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
                onLongClickLabel = stringResource(TLMR.strings.downloads_select),
            )
            .semantics { this.selected = selected },
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(0.72f).clip(RoundedCornerShape(18.dp))) {
            DownloadCover(title.cover, Modifier.fillMaxSize())
            if (selected) SelectedMark()
            title.bytes?.let { bytes ->
                Text(
                    text = downloadSizeText(bytes),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .background(DownloadLibraryColors.titleSizeBadge, CircleShape)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    color = DownloadLibraryColors.foreground,
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
        Text(
            text = title.title,
            modifier = Modifier.padding(start = 4.dp, top = 6.dp, end = 4.dp),
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = downloadCountText(anime, title.count),
            modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 4.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** A downloaded title as a row, with its source and size. */
@Composable
internal fun DownloadedTitleRow(
    title: DownloadedTitle,
    anime: Boolean,
    selected: Boolean,
    shape: Shape,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier, shape = shape, color = MaterialTheme.colorScheme.surfaceContainer) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick,
                    onLongClickLabel = stringResource(TLMR.strings.downloads_select),
                )
                .semantics { this.selected = selected }
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(width = 38.dp, height = 50.dp).clip(RoundedCornerShape(10.dp))) {
                DownloadCover(title.cover, Modifier.fillMaxSize())
                if (selected) SelectedMark()
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = title.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${downloadCountText(anime, title.count)} \u2022 ${title.sourceName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            title.bytes?.let { bytes ->
                Text(
                    text = downloadSizeText(bytes),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.accent,
                )
            }
        }
    }
}

@Composable
private fun BoxScope.SelectedMark() {
    Box(
        modifier = Modifier
            .matchParentSize()
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Outlined.CheckCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimary,
        )
    }
}
