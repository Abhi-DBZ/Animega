package eu.kanade.presentation.library

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.ConfirmDialog
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/**
 * Asked when entries with downloads are removed without the usual confirmation.
 *
 * @param onDismissRequest closes the dialog; on its own it leaves the entries in the library.
 * @param onConfirm removes the entries, along with their downloads when its argument is true.
 */
@Composable
fun DeleteRemovedDownloadsDialog(
    onDismissRequest: () -> Unit,
    onConfirm: (deleteDownloads: Boolean) -> Unit,
) {
    fun confirm(deleteDownloads: Boolean) {
        onDismissRequest()
        onConfirm(deleteDownloads)
    }

    ConfirmDialog(
        title = stringResource(TLMR.strings.delete_removed_downloads_title),
        onDismissRequest = onDismissRequest,
        onConfirm = { confirm(deleteDownloads = true) },
        text = stringResource(TLMR.strings.delete_removed_downloads_message),
    ) {
        FilledTonalButton(
            onClick = { confirm(deleteDownloads = false) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
        ) {
            Text(text = stringResource(TLMR.strings.delete_removed_downloads_keep))
        }
    }
}
