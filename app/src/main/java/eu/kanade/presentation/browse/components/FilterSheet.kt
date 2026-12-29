package eu.kanade.presentation.browse.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.accent
import tachiyomi.presentation.core.theme.header

/** How many options are still shown next to each other, instead of in a menu. */
private const val MAX_OPTION_CHIPS = 6

/** More options than this can be searched. */
private const val MIN_OPTIONS_TO_SEARCH = 12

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
                    FilledIconButton(
                        onClick = onSave,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.BookmarkAdd,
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
                    modifier = Modifier.heightIn(min = 48.dp),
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
                    Text(text = stringResource(TLMR.strings.filter_show_results))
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
        SelectMenu(
            label = filterName(label),
            options = options,
            selectedIndex = selectedIndex,
            onSelect = onSelect,
        )
        return
    }
    Column {
        ChipsHeading(filterName(label))
        FilterChips {
            options.forEachIndexed { index, option ->
                CheckFilterChip(
                    label = optionName(option),
                    checked = index == selectedIndex,
                    onClick = { onSelect(index) },
                )
            }
        }
    }
}

/** What it filters by, without the words that all filters of some sources start with. */
internal fun filterName(name: String): String = name.trim().replace(BROWSE_BY, "").ifEmpty { name }

/** Whether an option is only there to choose nothing, which some sources show like a placeholder in code. */
internal fun isPlaceholderOption(option: String): Boolean {
    return option.isBlank() || PLACEHOLDER_OPTION.matches(option.trim())
}

private val BROWSE_BY = Regex("^browse by\\s+", RegexOption.IGNORE_CASE)
private val PLACEHOLDER_OPTION = Regex("<\\s*(select|any|all|none)\\s*>", RegexOption.IGNORE_CASE)

@Composable
private fun optionName(option: Any?): String {
    val name = option?.toString().orEmpty()
    return if (isPlaceholderOption(name)) stringResource(TLMR.strings.filter_any) else name
}

/** One of many [options], which open below it. Coloured if it isn't the first one, which usually stands for all. */
@Composable
private fun SelectMenu(label: String, options: Array<out Any?>, selectedIndex: Int, onSelect: (Int) -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val isSet = selectedIndex > 0
    val contentColor = if (isSet) colors.onPrimaryContainer else colors.onSurface
    Column(
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Surface(
            onClick = { expanded = !expanded },
            shape = MaterialTheme.shapes.large,
            color = if (isSet) colors.primaryContainer else colors.surfaceContainerHighest,
            contentColor = contentColor,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label,
                        color = contentColor.copy(alpha = 0.7f),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        text = optionName(options.getOrNull(selectedIndex)),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = null,
                )
            }
        }
        AnimatedVisibility(visible = expanded) {
            OptionList(
                options = options.map { optionName(it) },
                selectedIndex = selectedIndex,
                onSelect = {
                    onSelect(it)
                    expanded = false
                },
            )
        }
    }
}

@Composable
private fun OptionList(options: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit) {
    val query = rememberTextFieldState()
    val shownOptions = options.withIndex().filter { (_, name) -> name.contains(query.text.trim(), ignoreCase = true) }
    // Starts with the selected one in sight, and the one before it to show that there are more
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = (selectedIndex - 1).coerceAtLeast(0))
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerHighest) {
        Column(modifier = Modifier.padding(8.dp)) {
            if (options.size > MIN_OPTIONS_TO_SEARCH) OptionSearchField(query)
            if (shownOptions.isEmpty()) {
                Text(
                    text = stringResource(MR.strings.no_results_found),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            LazyColumn(modifier = Modifier.heightIn(max = 280.dp), state = listState) {
                items(shownOptions, key = { it.index }) { (index, name) ->
                    OptionRow(name = name, selected = index == selectedIndex, onClick = { onSelect(index) })
                }
            }
        }
    }
}

@Composable
private fun OptionSearchField(query: TextFieldState) {
    val colors = MaterialTheme.colorScheme
    BasicTextField(
        state = query,
        modifier = Modifier
            .padding(bottom = 4.dp)
            .fillMaxWidth(),
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
        lineLimits = TextFieldLineLimits.SingleLine,
        cursorBrush = SolidColor(colors.accent),
        decorator = { field ->
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.surfaceContainerHigh)
                    .heightIn(min = 44.dp)
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = colors.onSurfaceVariant,
                )
                Box(modifier = Modifier.weight(1f)) {
                    if (query.text.isEmpty()) {
                        Text(
                            text = stringResource(MR.strings.action_search_hint),
                            color = colors.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                    field()
                }
            }
        },
    )
}

@Composable
private fun OptionRow(name: String, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val contentColor = if (selected) colors.onPrimaryContainer else colors.onSurface
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(if (selected) colors.primaryContainer else Color.Transparent)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 44.dp)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = name,
            modifier = Modifier.weight(1f),
            color = contentColor,
            style = MaterialTheme.typography.bodyLarge,
        )
        if (selected) {
            Icon(
                imageVector = MaterialSymbols.Rounded.Check,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = contentColor,
            )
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
        ChipsHeading(filterName(label))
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
                containerColor = colors.surfaceContainerHighest,
            )
        } else {
            FilterChipDefaults.filterChipColors(
                selectedContainerColor = colors.primary,
                selectedLabelColor = colors.onPrimary,
                selectedLeadingIconColor = colors.onPrimary,
                containerColor = colors.surfaceContainerHighest,
            )
        },
        border = null,
    )
}
