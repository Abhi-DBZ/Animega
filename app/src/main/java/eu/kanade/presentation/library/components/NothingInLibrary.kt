package eu.kanade.presentation.library.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.FilterListOff
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.screens.EmptyScreenAction

/** Shown instead of the library when no title matches the search or the filters. */
@Composable
internal fun NothingInLibrary(
    searchQuery: String?,
    onSearchEverywhere: (String) -> Unit,
    onClearFilters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (searchQuery.isNullOrEmpty()) {
        NoTitleMatchesFilters(onClearFilters = onClearFilters, modifier = modifier)
        return
    }
    EmptyScreen(
        message = stringResource(TLMR.strings.library_search_nothing, searchQuery),
        modifier = modifier,
        actions = listOf(
            EmptyScreenAction(
                stringRes = TLMR.strings.library_search_everywhere,
                icon = Icons.Outlined.Search,
                onClick = { onSearchEverywhere(searchQuery) },
            ),
        ),
        icon = Icons.Outlined.SearchOff,
        heading = MR.strings.no_results_found,
    )
}

/** Shown instead of titles that are all hidden by the filters of the library. */
@Composable
internal fun NoTitleMatchesFilters(onClearFilters: () -> Unit, modifier: Modifier = Modifier) {
    EmptyScreen(
        stringRes = TLMR.strings.filters_no_match,
        modifier = modifier,
        actions = listOf(
            EmptyScreenAction(
                stringRes = TLMR.strings.downloads_clear_filters,
                icon = Icons.Outlined.FilterListOff,
                onClick = onClearFilters,
            ),
        ),
        icon = Icons.Outlined.FilterList,
    )
}
