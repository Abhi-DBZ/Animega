package eu.kanade.presentation.download.library.components

import androidx.compose.runtime.Composable
import eu.kanade.presentation.components.ConfirmDialog
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
internal fun DeleteDownloadSelectionDialog(
    title: String,
    summary: String,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
) {
    ConfirmDialog(
        title = title,
        onDismissRequest = onDismiss,
        onConfirm = onDelete,
        text = "$summary\n\n${stringResource(TLMR.strings.downloads_delete_message)}",
    )
}
