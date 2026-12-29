package eu.kanade.presentation.history

import androidx.compose.runtime.Composable
import eu.kanade.presentation.components.ConfirmDialog
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun HistoryDeleteAllDialog(
    onDismissRequest: () -> Unit,
    onDelete: () -> Unit,
) {
    ConfirmDialog(
        title = stringResource(MR.strings.action_remove_everything),
        onDismissRequest = onDismissRequest,
        onConfirm = {
            onDelete()
            onDismissRequest()
        },
        text = stringResource(MR.strings.clear_history_confirmation),
        confirmLabel = stringResource(MR.strings.action_remove),
    )
}
