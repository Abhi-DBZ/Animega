package eu.kanade.presentation.download.library.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.FilledTonalIconButton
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
import eu.kanade.presentation.download.library.components.DownloadCover
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.TextButton
import tachiyomi.presentation.core.i18n.stringResource

/**
 * What the downloader is busy with.
 *
 * @property item the name of the episode or chapter.
 * @property isWorking false while it only waits for its turn.
 * @property fraction how much is done, from 0 to 1, or null if that isn't known.
 * @property queueSize how many downloads there are, this one included.
 */
internal class ActiveDownload(
    val title: String,
    val item: String,
    val cover: Any,
    val isWorking: Boolean,
    val fraction: Float?,
    val queueSize: Int,
    val isPaused: Boolean,
    val onToggle: () -> Unit,
)

@Composable
internal fun DownloadingNowSection(
    download: ActiveDownload,
    onOpenQueue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        Row(modifier = Modifier.padding(start = 4.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(TLMR.strings.downloads_now),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            TextButton(onClick = onOpenQueue) {
                Text(text = stringResource(TLMR.strings.downloads_open_queue))
            }
        }
        Surface(
            onClick = onOpenQueue,
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DownloadCover(download.cover, Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "${download.title} \u2022 ${download.item}",
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = download.statusText(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    DownloadBar(download, Modifier.fillMaxWidth().padding(top = 6.dp))
                }
                FilledTonalIconButton(onClick = download.onToggle) {
                    Icon(
                        imageVector = if (download.isPaused) Icons.Outlined.PlayArrow else Icons.Outlined.Pause,
                        contentDescription = stringResource(
                            if (download.isPaused) MR.strings.action_resume else MR.strings.action_pause,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun DownloadBar(download: ActiveDownload, modifier: Modifier = Modifier) {
    val fraction = download.fraction
    if (fraction == null && download.isWorking && !download.isPaused) {
        LinearProgressIndicator(modifier = modifier)
    } else {
        LinearProgressIndicator(progress = { fraction ?: 0f }, modifier = modifier)
    }
}

@Composable
private fun ActiveDownload.statusText(): String {
    if (isPaused) return stringResource(TLMR.strings.download_summary_paused, queueSize)
    val status = when {
        fraction != null -> "${(fraction * 100).toInt()}%"
        isWorking -> stringResource(TLMR.strings.download_state_preparing)
        else -> stringResource(TLMR.strings.download_state_queued)
    }
    if (queueSize == 1) return status
    return "$status \u2022 ${stringResource(TLMR.strings.download_summary_queued, queueSize - 1)}"
}
