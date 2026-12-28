package eu.kanade.presentation.more.settings.widget

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.AdaptiveSheet
import eu.kanade.presentation.components.SheetRow
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.ScrollbarLazyColumn
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun <T> MultiSelectListPreferenceWidget(
    values: Set<T>,
    title: String,
    subtitle: String?,
    icon: ImageVector?,
    entries: Map<out T, String>,
    onValuesChange: (Set<T>) -> Unit,
) {
    var isDialogShown by remember { mutableStateOf(false) }

    TextPreferenceWidget(
        title = title,
        subtitle = subtitle,
        icon = icon,
        onPreferenceClick = { isDialogShown = true },
    )

    if (isDialogShown) {
        MultiSelectListPreferenceDialog(
            title = title,
            values = values,
            entries = entries,
            onValuesChange = onValuesChange,
            onDismissRequest = { isDialogShown = false },
        )
    }
}

@Composable
fun <T> MultiSelectListPreferenceDialog(
    title: String?,
    values: Set<T>,
    entries: Map<out T, String>,
    onValuesChange: (Set<T>) -> Unit,
    onDismissRequest: () -> Unit,
    message: String? = null,
) {
    val selected = remember {
        entries.keys
            .filter { values.contains(it) }
            .toMutableStateList()
    }
    val options = remember(entries) { entries.toList() }

    AdaptiveSheet(onDismissRequest = onDismissRequest) {
        Column(modifier = Modifier.padding(top = 20.dp, bottom = 12.dp)) {
            PickerHeading(title = title, message = message)
            ScrollbarLazyColumn(modifier = Modifier.weight(1f, fill = false)) {
                itemsIndexed(options) { index, (key, label) ->
                    val isSelected = key in selected
                    SheetRow(
                        title = label,
                        shape = groupedRowShape(isFirst = index == 0, isLast = index == options.lastIndex),
                        onClick = { if (isSelected) selected.remove(key) else selected.add(key) },
                        isSelected = isSelected,
                        role = Role.Checkbox,
                        trailing = { Checkbox(checked = isSelected, onCheckedChange = null) },
                    )
                }
            }
            Row(
                modifier = Modifier.padding(start = 24.dp, top = 12.dp, end = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(onClick = onDismissRequest, modifier = Modifier.weight(1f)) {
                    Text(text = stringResource(MR.strings.action_cancel))
                }
                Button(
                    onClick = {
                        // Values without an entry stay, as they can't be unselected here
                        onValuesChange(
                            values.filterNot { it in entries.keys }.toMutableSet().apply { addAll(selected) },
                        )
                        onDismissRequest()
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(text = stringResource(MR.strings.action_ok))
                }
            }
        }
    }
}
