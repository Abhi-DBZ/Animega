package eu.kanade.presentation.more.storage

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.more.settings.widget.PrefsHorizontalPadding
import eu.kanade.tachiyomi.util.storage.DiskUtil
import eu.kanade.tachiyomi.util.toSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import mihon.app.di.appGraph
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import kotlin.time.Duration.Companion.milliseconds

/**
 * How much the downloads take, which titles take it, and what is left on the device.
 *
 * @param leftOutSize what titles take that aren't in [items]. It counts, but has no part of the bar.
 */
@Composable
internal fun StorageOverview(items: List<StorageItem>, leftOutSize: Long, modifier: Modifier = Modifier) {
    val total = remember(items, leftOutSize) { items.sumOf { it.size } + leftOutSize }
    val freeBytes = rememberFreeBytes(total)

    Surface(
        modifier = modifier
            .padding(horizontal = PrefsHorizontalPadding, vertical = 8.dp)
            .fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(TLMR.strings.downloads_used, total.toSize()),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            SegmentsBar(items = items, total = total)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = pluralStringResource(
                        TLMR.plurals.downloads_title_count,
                        items.size,
                        items.size,
                    ),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (freeBytes != null) {
                    Text(
                        text = stringResource(TLMR.strings.downloads_free, freeBytes.toSize()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** One part for each title, in its color. */
@Composable
private fun SegmentsBar(items: List<StorageItem>, total: Long) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(14.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
    ) {
        if (total <= 0L) return@Canvas
        var start = 0f
        items.forEach { item ->
            val width = size.width * item.size / total
            drawRect(color = item.color, topLeft = Offset(start, 0f), size = Size(width, size.height))
            start += width
        }
    }
}

@Composable
internal fun rememberFreeBytes(usedByDownloads: Long): Long? {
    val storageManager = LocalContext.current.appGraph.storageManager
    val freeBytes by produceState<Long?>(initialValue = null, usedByDownloads) {
        // The titles come in one by one
        delay(300.milliseconds)
        value = withContext(Dispatchers.IO) {
            storageManager.getDownloadsDirectory()
                ?.let { DiskUtil.getAvailableStorageSpace(it) }
                ?.takeIf { it >= 0L }
        }
    }
    return freeBytes
}
