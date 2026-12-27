package eu.kanade.presentation.download.library.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.ui.download.library.domain.DownloadStorageUsage

/** What each part of a [StorageBar] is drawn with. */
internal object StorageColors {
    val downloads: Color
        @Composable get() = MaterialTheme.colorScheme.primary

    val otherUsed: Color
        @Composable get() = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)

    val free: Color
        @Composable get() = MaterialTheme.colorScheme.secondaryContainer
}

/** How full the device is, with the downloads in front. */
@Composable
internal fun StorageBar(usage: DownloadStorageUsage, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().height(6.dp).clip(CircleShape)) {
        val parts = listOf(
            (usage.downloads ?: 0L) to StorageColors.downloads,
            usage.otherUsed to StorageColors.otherUsed,
            usage.free to StorageColors.free,
        )
        parts.forEach { (bytes, color) ->
            if (bytes > 0) Box(Modifier.weight(bytes.toFloat()).fillMaxHeight().background(color))
        }
    }
}
