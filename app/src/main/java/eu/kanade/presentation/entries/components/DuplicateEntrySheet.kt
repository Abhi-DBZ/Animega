package eu.kanade.presentation.entries.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.RowSheet
import eu.kanade.presentation.components.SheetRow
import eu.kanade.presentation.more.settings.widget.groupedRowShape
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/** Asks what to do with a title that is already in the library from another source. */
@Composable
internal fun DuplicateEntrySheet(
    onDismissRequest: () -> Unit,
    onOpen: () -> Unit,
    onMigrate: () -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rows = listOf(
        Triple(MR.strings.action_show_manga, Icons.Outlined.Book, onOpen),
        Triple(MR.strings.action_migrate_duplicate, Icons.Outlined.SwapVert, onMigrate),
        Triple(MR.strings.action_add_anyway, Icons.Outlined.Add, onAdd),
    )
    RowSheet(
        title = stringResource(TLMR.strings.duplicate_title),
        onDismissRequest = onDismissRequest,
        subtitle = stringResource(MR.strings.confirm_add_duplicate_manga),
        modifier = modifier,
    ) {
        rows.forEachIndexed { index, (label, icon, onClick) ->
            SheetRow(
                title = stringResource(label),
                shape = groupedRowShape(isFirst = index == 0, isLast = index == rows.lastIndex),
                onClick = {
                    onDismissRequest()
                    onClick()
                },
                icon = icon,
            )
        }
        OutlinedButton(
            onClick = onDismissRequest,
            modifier = Modifier
                .padding(start = 24.dp, top = 14.dp, end = 24.dp)
                .fillMaxWidth(),
        ) {
            Text(text = stringResource(MR.strings.action_cancel))
        }
    }
}
