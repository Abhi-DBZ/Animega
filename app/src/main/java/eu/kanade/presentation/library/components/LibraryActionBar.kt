package eu.kanade.presentation.library.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material3.Badge
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.browse.components.SourceFilterButton
import eu.kanade.presentation.components.FloatingSearchBar
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/**
 * What can be done with the library, floating at the bottom where the thumb reaches it.
 *
 * @param searchQuery the button for the search grows into a text field for it, unless it's null.
 * @param onClickReshuffle null unless the titles are in a random order.
 * @param categoryName see [LibraryOverflowMenu].
 */
@Composable
internal fun LibraryActionBar(
    hasActiveFilters: Boolean,
    searchQuery: String?,
    onSearchQueryChange: (String?) -> Unit,
    onClickFilter: () -> Unit,
    onClickReshuffle: (() -> Unit)?,
    categoryName: String?,
    onClickRefresh: () -> Unit,
    onClickGlobalUpdate: () -> Unit,
    onClickCheckEveryEntry: (() -> Unit)?,
    onClickOpenRandomEntry: () -> Unit,
    onClickSyncNow: (() -> Unit)?,
    onClickReindexDownloads: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FloatingSearchBar(
        searchQuery = searchQuery,
        onSearchQueryChange = onSearchQueryChange,
        modifier = modifier,
        sideButton = {
            Box {
                SourceFilterButton(hasFilters = true, onClick = onClickFilter)
                if (hasActiveFilters) {
                    // Tells that some titles are left out
                    Badge(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(2.dp)
                            .size(12.dp),
                        containerColor = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }
        },
    ) {
        if (onClickReshuffle != null) {
            IconButton(onClick = onClickReshuffle) {
                Icon(
                    imageVector = Icons.Outlined.Shuffle,
                    contentDescription = stringResource(TLMR.strings.action_reshuffle_library),
                )
            }
        }
        LibraryOverflowMenu(
            categoryName = categoryName,
            onUpdateLibrary = onClickGlobalUpdate,
            onUpdateCategory = onClickRefresh,
            onCheckEveryEntry = onClickCheckEveryEntry,
            onSyncLibrary = onClickSyncNow,
            onReindexDownloads = onClickReindexDownloads,
            onOpenRandomEntry = onClickOpenRandomEntry,
        )
    }
}
