package eu.kanade.presentation.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.more.settings.widget.groupedRowShape

/** Something to do in a menu, with its whole name. */
internal class MenuItem(val label: String, val icon: ImageVector, val onClick: () -> Unit)

/**
 * Items that belong together in a sheet. Nothing is shown without [items].
 *
 * @param onDismissRequest closes the sheet before what was tapped happens.
 */
@Composable
internal fun SheetMenuGroup(items: List<MenuItem>, onDismissRequest: () -> Unit, title: String? = null) {
    if (items.isEmpty()) return
    Column(modifier = Modifier.padding(bottom = 10.dp)) {
        if (title != null) {
            Text(
                text = title,
                modifier = Modifier
                    .padding(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 6.dp)
                    .semantics { heading() },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        items.forEachIndexed { index, item ->
            SheetRow(
                title = item.label,
                icon = item.icon,
                shape = groupedRowShape(isFirst = index == 0, isLast = index == items.lastIndex),
                onClick = {
                    onDismissRequest()
                    item.onClick()
                },
            )
        }
    }
}
