package eu.kanade.tachiyomi.ui.browse.manga.source.browse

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
import eu.kanade.tachiyomi.source.model.Filter
import eu.kanade.tachiyomi.source.model.FilterList
import tachiyomi.core.common.preference.TriState
import tachiyomi.presentation.core.components.CheckboxItem
import tachiyomi.presentation.core.components.CollapsibleBox
import tachiyomi.presentation.core.components.HeadingItem
import tachiyomi.presentation.core.components.TextItem
import tachiyomi.presentation.core.components.TriStateItem

@Composable
fun SourceFilterMangaDialog(
    onDismissRequest: () -> Unit,
    filters: FilterList,
    onReset: () -> Unit,
    onFilter: () -> Unit,
    onUpdate: (FilterList) -> Unit,
) {
    val updateFilters = { onUpdate(filters) }

    FilterSheet(
        onDismissRequest = onDismissRequest,
        onReset = onReset,
        onFilter = onFilter,
    ) {
        items(filters) {
            FilterItem(it, updateFilters)
        }
    }
}

@Composable
private fun FilterItem(filter: Filter<*>, onUpdate: () -> Unit) {
    when (filter) {
        is Filter.Header -> {
            HeadingItem(filter.name)
        }

        is Filter.Separator -> {
            Spacer(modifier = Modifier.height(8.dp))
        }

        is Filter.CheckBox -> {
            CheckboxItem(
                label = filter.name,
                checked = filter.state,
            ) {
                filter.state = !filter.state
                onUpdate()
            }
        }

        is Filter.TriState -> {
            TriStateItem(
                label = filter.name,
                state = filter.state.toTriStateFilter(),
            ) {
                filter.state = filter.state.toTriStateFilter().next().toTriStateInt()
                onUpdate()
            }
        }

        is Filter.Text -> {
            TextItem(
                label = filter.name,
                value = filter.state,
            ) {
                filter.state = it
                onUpdate()
            }
        }

        is Filter.Select<*> -> {
            SelectFilter(
                label = filter.name,
                options = filter.values,
                selectedIndex = filter.state,
                onSelect = {
                    filter.state = it
                    onUpdate()
                },
            )
        }

        is Filter.Sort -> {
            SortFilter(
                label = filter.name,
                options = filter.values,
                selectedIndex = filter.state?.index,
                ascending = filter.state?.ascending ?: false,
            ) { index, ascending ->
                filter.state = Filter.Sort.Selection(index = index, ascending = ascending)
                onUpdate()
            }
        }

        is Filter.Group<*> -> {
            CollapsibleBox(
                heading = filter.name,
            ) {
                val filters = filter.state.filterIsInstance<Filter<*>>()
                if (filters.all { it is Filter.CheckBox || it is Filter.TriState }) {
                    FilterChips {
                        filters.forEach { FilterChipItem(filter = it, onUpdate = onUpdate) }
                    }
                } else {
                    Column {
                        filters.forEach { FilterItem(filter = it, onUpdate = onUpdate) }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterChipItem(filter: Filter<*>, onUpdate: () -> Unit) {
    when (filter) {
        is Filter.CheckBox -> CheckFilterChip(
            label = filter.name,
            checked = filter.state,
            onClick = {
                filter.state = !filter.state
                onUpdate()
            },
        )

        is Filter.TriState -> TriStateFilterChip(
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
        Filter.TriState.STATE_IGNORE -> TriState.DISABLED
        Filter.TriState.STATE_INCLUDE -> TriState.ENABLED_IS
        Filter.TriState.STATE_EXCLUDE -> TriState.ENABLED_NOT
        else -> TriState.DISABLED
    }
}

private fun TriState.toTriStateInt(): Int {
    return when (this) {
        TriState.DISABLED -> Filter.TriState.STATE_IGNORE
        TriState.ENABLED_IS -> Filter.TriState.STATE_INCLUDE
        TriState.ENABLED_NOT -> Filter.TriState.STATE_EXCLUDE
    }
}
