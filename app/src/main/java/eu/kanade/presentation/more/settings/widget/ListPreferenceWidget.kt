package eu.kanade.presentation.more.settings.widget

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.AdaptiveSheet
import eu.kanade.presentation.components.SheetRow
import eu.kanade.presentation.components.SheetTitle
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Check
import tachiyomi.presentation.core.components.ScrollbarLazyColumn

@Composable
fun <T> ListPreferenceWidget(
    value: T,
    title: String,
    subtitle: String?,
    icon: ImageVector?,
    entries: Map<out T, String>,
    onValueChange: (T) -> Unit,
    dialogMessage: String? = null,
) {
    var isDialogShown by remember { mutableStateOf(false) }

    TextPreferenceWidget(
        title = title,
        subtitle = subtitle,
        icon = icon,
        onPreferenceClick = { isDialogShown = true },
    )

    if (isDialogShown) {
        ListPreferenceDialog(
            title = title,
            value = value,
            entries = entries,
            onValueChange = onValueChange,
            onDismissRequest = { isDialogShown = false },
            message = dialogMessage,
        )
    }
}

@Composable
fun <T> ListPreferenceDialog(
    title: String?,
    value: T,
    entries: Map<out T, String>,
    onValueChange: (T) -> Unit,
    onDismissRequest: () -> Unit,
    message: String? = null,
) {
    val options = remember(entries) { entries.toList() }
    val selectedIndex = options.indexOfFirst { it.first == value }
    // Starts at the selected one, with a few before it to show there are more
    val state = rememberLazyListState(initialFirstVisibleItemIndex = (selectedIndex - 2).coerceAtLeast(0))

    AdaptiveSheet(onDismissRequest = onDismissRequest) {
        Column(modifier = Modifier.padding(vertical = 20.dp)) {
            PickerHeading(title = title, message = message)
            ScrollbarLazyColumn(modifier = Modifier.weight(1f, fill = false), state = state) {
                itemsIndexed(options) { index, (key, label) ->
                    val isSelected = index == selectedIndex
                    SheetRow(
                        title = label,
                        shape = groupedRowShape(isFirst = index == 0, isLast = index == options.lastIndex),
                        onClick = {
                            if (!isSelected) onValueChange(key)
                            onDismissRequest()
                        },
                        isSelected = isSelected,
                        role = Role.RadioButton,
                        trailing = {
                            if (isSelected) Icon(imageVector = MaterialSymbols.Rounded.Check, contentDescription = null)
                        },
                    )
                }
            }
        }
    }
}

@Composable
internal fun PickerHeading(title: String?, message: String?) {
    if (title != null) {
        SheetTitle(title = title, subtitle = message)
    } else if (message != null) {
        Text(text = message, modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 14.dp))
    }
}

@Composable
internal fun PreferenceDialogMessage(message: String) {
    Text(text = message, modifier = Modifier.padding(bottom = 8.dp))
}
