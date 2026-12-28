package eu.kanade.presentation.browse.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.AdaptiveSheet
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.ArrowDownward
import mihon.icons.materialsymbols.rounded.ArrowUpward
import mihon.icons.materialsymbols.rounded.Check
import mihon.icons.materialsymbols.rounded.Close
import tachiyomi.core.common.preference.TriState
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.components.SelectItem
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.header

/** How many options are still shown next to each other, instead of in a menu. */
private const val MAX_OPTION_CHIPS = 6

/**
 * The filters of a source, with the buttons always in reach below them.
 *
 * @param onSave keeps the search, null if that isn't possible.
 */
@Composable
internal fun FilterSheet(
    onDismissRequest: () -> Unit,
    onReset: () -> Unit,
    onFilter: () -> Unit,
    onSave: (() -> Unit)? = null,
    content: LazyListScope.() -> Unit,
) {
    AdaptiveSheet(onDismissRequest = onDismissRequest) {
        Column {
            Row(
                modifier = Modifier
                    .heightIn(min = 64.dp)
                    .padding(start = 24.dp, top = 8.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(AYMR.strings.player_sheets_filters_title),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                if (onSave != null) {
                    IconButton(onClick = onSave) {
                        Icon(
                            imageVector = Icons.Default.Save,
                            contentDescription = stringResource(MR.strings.action_save),
                        )
                    }
                }
            }
            LazyColumn(
                modifier = Modifier.weight(1f, fill = false),
                contentPadding = PaddingValues(bottom = 8.dp),
                content = content,
            )
            Row(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onReset,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                ) {
                    Text(text = stringResource(MR.strings.action_reset))
                }
                Button(
                    onClick = {
                        onFilter()
                        onDismissRequest()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                ) {
                    Text(text = stringResource(MR.strings.action_filter))
                }
            }
        }
    }
}

@Composable
internal fun FilterChips(modifier: Modifier = Modifier, content: @Composable FlowRowScope.() -> Unit) {
    FlowRow(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

@Composable
private fun ChipsHeading(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(start = 24.dp, top = 12.dp, end = 24.dp, bottom = 4.dp),
        style = MaterialTheme.typography.header,
    )
}

/** One of [options], as chips if they are few and as a menu otherwise. */
@Composable
internal fun SelectFilter(label: String, options: Array<out Any?>, selectedIndex: Int, onSelect: (Int) -> Unit) {
    if (options.size > MAX_OPTION_CHIPS) {
        SelectItem(
            label = label,
            options = options,
            selectedIndex = selectedIndex,
            onSelect = onSelect,
        )
        return
    }
    Column {
        ChipsHeading(label)
        FilterChips {
            options.forEachIndexed { index, option ->
                CheckFilterChip(
                    label = option.toString(),
                    checked = index == selectedIndex,
                    onClick = { onSelect(index) },
                )
            }
        }
    }
}

/** Tapping the selected one turns the order around. */
@Composable
internal fun SortFilter(
    label: String,
    options: Array<String>,
    selectedIndex: Int?,
    ascending: Boolean,
    onSelect: (index: Int, ascending: Boolean) -> Unit,
) {
    Column {
        ChipsHeading(label)
        FilterChips {
            options.forEachIndexed { index, option ->
                val isSelected = index == selectedIndex
                val arrow = if (ascending) {
                    MaterialSymbols.Rounded.ArrowUpward
                } else {
                    MaterialSymbols.Rounded.ArrowDownward
                }
                IconFilterChip(
                    label = option,
                    icon = arrow.takeIf { isSelected },
                    onClick = { onSelect(index, if (isSelected) !ascending else ascending) },
                )
            }
        }
    }
}

@Composable
internal fun CheckFilterChip(label: String, checked: Boolean, onClick: () -> Unit) {
    IconFilterChip(
        label = label,
        icon = MaterialSymbols.Rounded.Check.takeIf { checked },
        onClick = onClick,
    )
}

/** With a check if only titles with it are wanted, and red with a cross if none with it are. */
@Composable
internal fun TriStateFilterChip(label: String, state: TriState, onClick: () -> Unit) {
    IconFilterChip(
        label = label,
        icon = when (state) {
            TriState.DISABLED -> null
            TriState.ENABLED_IS -> MaterialSymbols.Rounded.Check
            TriState.ENABLED_NOT -> MaterialSymbols.Rounded.Close
        },
        onClick = onClick,
        isExcluded = state == TriState.ENABLED_NOT,
    )
}

/** @param icon null if the chip isn't selected. */
@Composable
private fun IconFilterChip(label: String, icon: ImageVector?, onClick: () -> Unit, isExcluded: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    FilterChip(
        selected = icon != null,
        onClick = onClick,
        label = { Text(text = label) },
        leadingIcon = icon?.let {
            {
                Icon(
                    imageVector = it,
                    contentDescription = null,
                    modifier = Modifier.size(FilterChipDefaults.IconSize),
                )
            }
        },
        shape = CircleShape,
        colors = if (isExcluded) {
            FilterChipDefaults.filterChipColors(
                selectedContainerColor = colors.errorContainer,
                selectedLabelColor = colors.onErrorContainer,
                selectedLeadingIconColor = colors.onErrorContainer,
            )
        } else {
            FilterChipDefaults.filterChipColors(
                selectedContainerColor = colors.primaryContainer,
                selectedLabelColor = colors.onPrimaryContainer,
                selectedLeadingIconColor = colors.onPrimaryContainer,
            )
        },
    )
}
