package eu.kanade.presentation.library.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.AdaptiveSheet
import eu.kanade.presentation.more.settings.widget.MenuItemWidget
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.automirroredrounded.Label
import mihon.icons.materialsymbols.rounded.MoreVert
import mihon.icons.materialsymbols.rounded.Refresh
import mihon.icons.materialsymbols.rounded.Sync
import mihon.icons.materialsymbols.rounded.TravelExplore
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/**
 * The library's overflow menu. Every action says what it covers, since updating the library and
 * updating a category only differ in how much they check.
 *
 * @param categoryName the open tab, or null when there is only one: updating it would then be the
 * same as updating the library.
 * @param onCheckEveryEntry updates the library without skipping the entries not predicted to
 * release today; null when updates don't skip them.
 * @param onSyncLibrary null when no sync service is set up, as syncing would do nothing.
 */
@Composable
internal fun LibraryOverflowMenu(
    categoryName: String?,
    onUpdateLibrary: () -> Unit,
    onUpdateCategory: () -> Unit,
    onCheckEveryEntry: (() -> Unit)?,
    onSyncLibrary: (() -> Unit)?,
    onReindexDownloads: () -> Unit,
    onOpenRandomEntry: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    fun close(action: () -> Unit): () -> Unit = {
        expanded = false
        action()
    }

    IconButton(onClick = { expanded = true }) {
        Icon(
            imageVector = MaterialSymbols.Rounded.MoreVert,
            contentDescription = stringResource(MR.strings.action_menu_overflow_description),
        )
    }
    if (!expanded) return

    val updateActions = listOfNotNull(
        LibraryAction(
            icon = MaterialSymbols.Rounded.Refresh,
            title = stringResource(MR.strings.action_update_library),
            summary = stringResource(TLMR.strings.library_menu_update_library_summary),
            onClick = close(onUpdateLibrary),
        ),
        categoryName?.let {
            LibraryAction(
                icon = MaterialSymbols.AutoMirroredRounded.Label,
                title = stringResource(TLMR.strings.library_menu_update_category, it),
                summary = stringResource(TLMR.strings.library_menu_update_category_summary),
                onClick = close(onUpdateCategory),
            )
        },
        onCheckEveryEntry?.let {
            LibraryAction(
                icon = MaterialSymbols.Rounded.TravelExplore,
                title = stringResource(TLMR.strings.library_menu_check_every_entry),
                summary = stringResource(TLMR.strings.library_menu_check_every_entry_summary),
                onClick = close(it),
            )
        },
    )
    val otherActions = listOfNotNull(
        onSyncLibrary?.let {
            LibraryAction(
                icon = MaterialSymbols.Rounded.Sync,
                title = stringResource(TLMR.strings.sync_library),
                summary = stringResource(TLMR.strings.library_menu_sync_summary),
                onClick = close(it),
            )
        },
        LibraryAction(
            icon = Icons.Outlined.FolderOpen,
            title = stringResource(MR.strings.pref_invalidate_download_cache),
            summary = stringResource(TLMR.strings.library_menu_reindex_downloads_summary),
            onClick = close(onReindexDownloads),
        ),
        LibraryAction(
            icon = Icons.Outlined.Shuffle,
            title = stringResource(MR.strings.action_open_random_manga),
            summary = stringResource(TLMR.strings.library_menu_random_summary),
            onClick = close(onOpenRandomEntry),
        ),
    )

    AdaptiveSheet(onDismissRequest = { expanded = false }) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(vertical = 20.dp),
        ) {
            Text(
                text = stringResource(MR.strings.label_library),
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 16.dp),
                style = MaterialTheme.typography.titleLarge,
            )
            LibraryActionGroup(updateActions)
            Spacer(modifier = Modifier.height(12.dp))
            LibraryActionGroup(otherActions)
        }
    }
}

private class LibraryAction(
    val icon: ImageVector,
    val title: String,
    val summary: String,
    val onClick: () -> Unit,
)

@Composable
private fun LibraryActionGroup(actions: List<LibraryAction>) {
    actions.forEachIndexed { index, action ->
        MenuItemWidget(
            title = action.title,
            subtitle = action.summary,
            icon = action.icon,
            isFirst = index == 0,
            isLast = index == actions.lastIndex,
            onClick = action.onClick,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            trailing = {},
        )
    }
}
