package eu.kanade.presentation.download.library.catalog

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.download.library.components.DownloadsFilterMenuHeading
import eu.kanade.presentation.download.library.components.DownloadsFilterOption
import eu.kanade.tachiyomi.ui.download.library.domain.DownloadSort
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedTitle
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.PopupMenu
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.accent

/** The "Downloaded titles" heading, with the switch between covers and list, the sorting and the filters. */
@Composable
internal fun DownloadedTitlesHeader(
    shownCount: Int,
    titleCount: Int,
    filtered: Boolean,
    showAsList: Boolean,
    membership: Boolean?,
    sources: List<DownloadedTitle>,
    selectedSource: DownloadedTitle?,
    sort: DownloadSort,
    onShowAsList: (Boolean) -> Unit,
    onMembership: (Boolean?) -> Unit,
    onSource: (Long?) -> Unit,
    onSort: (DownloadSort) -> Unit,
    onReset: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                text = stringResource(TLMR.strings.downloads_your_library),
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            if (filtered) {
                Text(
                    text = stringResource(TLMR.strings.downloads_showing_titles, shownCount, titleCount),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        IconButton(onClick = { onShowAsList(!showAsList) }) {
            Icon(
                imageVector = if (showAsList) Icons.Outlined.GridView else Icons.AutoMirrored.Outlined.ViewList,
                contentDescription = stringResource(
                    if (showAsList) TLMR.strings.downloads_show_covers else TLMR.strings.downloads_show_list,
                ),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        HeaderMenu(
            icon = Icons.AutoMirrored.Outlined.Sort,
            label = stringResource(MR.strings.action_sort),
            active = sort != DownloadSort.Title,
        ) { close ->
            DownloadSort.entries.forEach { choice ->
                DownloadsFilterOption(stringResource(choice.label), close, selected = sort == choice) {
                    onSort(choice)
                }
            }
        }
        HeaderMenu(
            icon = Icons.Outlined.FilterList,
            label = stringResource(MR.strings.action_filter),
            active = membership != null || selectedSource != null,
        ) { close ->
            FilterOptions(
                membership = membership,
                sources = sources,
                selectedSource = selectedSource,
                onMembership = onMembership,
                onSource = onSource,
                close = close,
            )
            if (onReset != null) {
                HorizontalDivider(Modifier.padding(vertical = 4.dp))
                DownloadsFilterOption(stringResource(TLMR.strings.downloads_clear_filters), close, onClick = onReset)
            }
        }
    }
}

@Composable
private fun FilterOptions(
    membership: Boolean?,
    sources: List<DownloadedTitle>,
    selectedSource: DownloadedTitle?,
    onMembership: (Boolean?) -> Unit,
    onSource: (Long?) -> Unit,
    close: () -> Unit,
) {
    DownloadsFilterMenuHeading(stringResource(MR.strings.label_library))
    DownloadsFilterOption(
        stringResource(TLMR.strings.downloads_all_titles),
        close,
        selected = membership == null,
    ) { onMembership(null) }
    DownloadsFilterOption(
        stringResource(TLMR.strings.downloads_in_library),
        close,
        selected = membership == true,
    ) { onMembership(true) }
    DownloadsFilterOption(
        stringResource(TLMR.strings.downloads_outside_library),
        close,
        selected = membership == false,
    ) { onMembership(false) }
    if (sources.size > 1 || selectedSource != null) {
        HorizontalDivider(Modifier.padding(vertical = 4.dp))
        DownloadsFilterMenuHeading(stringResource(MR.strings.label_sources))
        DownloadsFilterOption(
            stringResource(TLMR.strings.downloads_all_sources),
            close,
            selected = selectedSource == null,
        ) { onSource(null) }
        sources.forEach { title ->
            DownloadsFilterOption(
                title.sourceName,
                close,
                selected = selectedSource?.sourceId == title.sourceId,
            ) { onSource(title.sourceId) }
        }
    }
}

/** An icon that opens a menu; coloured while what is chosen in it changes the list. */
@Composable
private fun HeaderMenu(
    icon: ImageVector,
    label: String,
    active: Boolean,
    options: @Composable (close: () -> Unit) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) MaterialTheme.colorScheme.accent else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        PopupMenu(expanded = expanded, onDismissRequest = { expanded = false }) { options { expanded = false } }
    }
}
