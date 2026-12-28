package eu.kanade.tachiyomi.ui.browse.anime.source.browse

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.browse.components.CheckFilterChip
import eu.kanade.presentation.browse.components.FilterChips
import eu.kanade.presentation.browse.components.FilterSheet
import eu.kanade.presentation.browse.components.SelectFilter
import eu.kanade.presentation.browse.components.SortFilter
import eu.kanade.presentation.browse.components.TriStateFilterChip
import eu.kanade.tachiyomi.animesource.model.AnimeFilter
import eu.kanade.tachiyomi.animesource.model.AnimeFilterList
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import tachiyomi.core.common.preference.TriState
import tachiyomi.domain.source.anime.model.EXHSavedSearch
import tachiyomi.presentation.core.components.CheckboxItem
import tachiyomi.presentation.core.components.CollapsibleBox
import tachiyomi.presentation.core.components.HeadingItem
import tachiyomi.presentation.core.components.TextItem
import tachiyomi.presentation.core.components.TriStateItem

@Composable
fun SourceFilterAnimeDialog(
    onDismissRequest: () -> Unit,
    filters: AnimeFilterList,
    onReset: () -> Unit,
    onFilter: () -> Unit,
    onUpdate: (AnimeFilterList) -> Unit,
    // SY -->
    startExpanded: Boolean,
    savedSearches: ImmutableList<EXHSavedSearch>,
    onSave: () -> Unit,
    onSavedSearch: (EXHSavedSearch) -> Unit,
    onSavedSearchPress: (EXHSavedSearch) -> Unit,
    // KMK -->
    onSavedSearchPressDesc: String,
    shouldShowSavingButton: Boolean = true,
    // KMK <--
    // SY <--
) {
    val updateFilters = { onUpdate(filters) }

    FilterSheet(
        onDismissRequest = onDismissRequest,
        onReset = onReset,
        onFilter = onFilter,
        onSave = onSave.takeIf { shouldShowSavingButton },
    ) {
        item {
            SavedSearchItem(
                savedSearches = savedSearches,
                onSavedSearch = onSavedSearch,
                onSavedSearchPress = onSavedSearchPress,
                // KMK -->
                onSavedSearchPressDesc = onSavedSearchPressDesc,
                // KMK <--
            )
        }
        items(filters) {
            FilterItem(it, updateFilters, startExpanded)
        }
    }
}

@Composable
private fun FilterItem(filter: AnimeFilter<*>, onUpdate: () -> Unit, startExpanded: Boolean) {
    when (filter) {
        // SY -->
        is AnimeFilter.AutoComplete -> {
            AutoCompleteItem(
                name = filter.name,
                state = filter.state.toImmutableList(),
                hint = filter.hint,
                values = filter.values.toImmutableList(),
                skipAutoFillTags = filter.skipAutoFillTags.toImmutableList(),
                validPrefixes = filter.validPrefixes.toImmutableList(),
            ) {
                filter.state = it
                onUpdate()
            }
        }

        // SY <--

        is AnimeFilter.Header -> {
            HeadingItem(filter.name)
        }

        is AnimeFilter.Separator -> {
            Spacer(modifier = Modifier.height(8.dp))
        }

        is AnimeFilter.CheckBox -> {
            CheckboxItem(
                label = filter.name,
                checked = filter.state,
            ) {
                filter.state = !filter.state
                onUpdate()
            }
        }

        is AnimeFilter.TriState -> {
            TriStateItem(
                label = filter.name,
                state = filter.state.toTriStateFilter(),
            ) {
                filter.state = filter.state.toTriStateFilter().next().toTriStateInt()
                onUpdate()
            }
        }

        is AnimeFilter.Text -> {
            TextItem(
                label = filter.name,
                value = filter.state,
            ) {
                filter.state = it
                onUpdate()
            }
        }

        is AnimeFilter.Select<*> -> {
            SelectFilter(
                label = filter.name,
                options = filter.values,
                selectedIndex = filter.state,
            ) {
                filter.state = it
                onUpdate()
            }
        }

        is AnimeFilter.Sort -> {
            SortFilter(
                label = filter.name,
                options = filter.values,
                selectedIndex = filter.state?.index,
                ascending = filter.state?.ascending ?: false,
            ) { index, ascending ->
                filter.state = AnimeFilter.Sort.Selection(index = index, ascending = ascending)
                onUpdate()
            }
        }

        is AnimeFilter.Group<*> -> {
            CollapsibleBox(
                heading = filter.name,
                // SY -->
                startExpanded = startExpanded,
                // SY <--
            ) {
                val filters = filter.state.filterIsInstance<AnimeFilter<*>>()
                if (filters.all { it is AnimeFilter.CheckBox || it is AnimeFilter.TriState }) {
                    FilterChips {
                        filters.forEach { FilterChipItem(filter = it, onUpdate = onUpdate) }
                    }
                } else {
                    Column {
                        filters.forEach { FilterItem(filter = it, onUpdate = onUpdate, startExpanded = startExpanded) }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterChipItem(filter: AnimeFilter<*>, onUpdate: () -> Unit) {
    when (filter) {
        is AnimeFilter.CheckBox -> CheckFilterChip(
            label = filter.name,
            checked = filter.state,
            onClick = {
                filter.state = !filter.state
                onUpdate()
            },
        )

        is AnimeFilter.TriState -> TriStateFilterChip(
            label = filter.name,
            state = filter.state.toTriStateFilter(),
            onClick = {
                filter.state = filter.state.toTriStateFilter().next().toTriStateInt()
                onUpdate()
            },
        )

        else -> Unit
    }
}

private fun Int.toTriStateFilter(): TriState {
    return when (this) {
        AnimeFilter.TriState.STATE_IGNORE -> TriState.DISABLED
        AnimeFilter.TriState.STATE_INCLUDE -> TriState.ENABLED_IS
        AnimeFilter.TriState.STATE_EXCLUDE -> TriState.ENABLED_NOT
        else -> TriState.DISABLED
    }
}

private fun TriState.toTriStateInt(): Int {
    return when (this) {
        TriState.DISABLED -> AnimeFilter.TriState.STATE_IGNORE
        TriState.ENABLED_IS -> AnimeFilter.TriState.STATE_INCLUDE
        TriState.ENABLED_NOT -> AnimeFilter.TriState.STATE_EXCLUDE
    }
}
