package eu.kanade.presentation.library.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FilterList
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
import eu.kanade.presentation.components.BarTools
import eu.kanade.presentation.components.FloatingSearchBar
import eu.kanade.presentation.components.LocalBarToolsHost
import eu.kanade.presentation.components.ProvideBarTools
import tachiyomi.i18n.MR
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
    val menu = @Composable {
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

    val toolsHost = LocalBarToolsHost.current
    if (toolsHost != null) {
        // The bar with the main tabs has them, and makes way for the text field of the search
        ProvideBarTools(
            host = toolsHost,
            tools = BarTools(
                isSearching = searchQuery != null,
                hasActiveFilters = hasActiveFilters,
                onSearch = { onSearchQueryChange("") },
                onClickFilter = onClickFilter,
                menu = menu,
            ),
        )
        if (searchQuery == null) return
    }

    FloatingSearchBar(
        searchQuery = searchQuery,
        onSearchQueryChange = onSearchQueryChange,
        modifier = modifier,
        sideButton = { LibraryFilterButton(hasActiveFilters = hasActiveFilters, onClick = onClickFilter) },
    ) {
        menu()
    }
}

/** Opens the sheet with the filters. */
@Composable
internal fun LibraryFilterButton(
    hasActiveFilters: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box {
        SourceFilterButton(hasFilters = true, onClick = onClick, modifier = modifier)
        if (hasActiveFilters) ActiveFiltersBadge(modifier = Modifier.align(Alignment.TopEnd))
    }
}

/** Tells that some titles are left out. */
@Composable
private fun ActiveFiltersBadge(modifier: Modifier = Modifier) {
    Badge(
        modifier = modifier
            .padding(2.dp)
            .size(12.dp),
        containerColor = MaterialTheme.colorScheme.tertiary,
    )
}

/** What the bar with the main tabs has no room for, in the toolbar of the library. */
@Composable
internal fun LibraryToolbarTools() {
    val host = LocalBarToolsHost.current ?: return
    val tools = host.tools ?: return
    if (host.style.filterOnTop) {
        Box {
            IconButton(onClick = tools.onClickFilter) {
                Icon(
                    imageVector = Icons.Outlined.FilterList,
                    contentDescription = stringResource(MR.strings.action_filter),
                )
            }
            if (tools.hasActiveFilters) {
                ActiveFiltersBadge(modifier = Modifier.align(Alignment.TopEnd).padding(6.dp))
            }
        }
    }
    if (host.style.menuOnTop) tools.menu()
}
