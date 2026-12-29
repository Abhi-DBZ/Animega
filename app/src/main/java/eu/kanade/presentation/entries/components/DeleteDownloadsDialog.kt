package eu.kanade.presentation.entries.components

import android.text.format.Formatter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import eu.kanade.presentation.components.ConfirmDialog
import eu.kanade.presentation.components.ConfirmDialogText
import eu.kanade.tachiyomi.data.download.DownloadsToDelete
import kotlinx.coroutines.CancellationException
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource

/** @param getDownloads looks up what would be deleted, which can take a moment. */
@Composable
fun DeleteDownloadsDialog(
    getDownloads: suspend () -> DownloadsToDelete,
    onDismissRequest: () -> Unit,
    onConfirm: () -> Unit,
) {
    val downloads by produceState<DownloadsToDelete?>(initialValue = null) {
        value = try {
            getDownloads()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, e)
            DownloadsToDelete(canDelete = true)
        }
    }
    val count = downloads?.count ?: 0
    val bytes = downloads?.bytes ?: 0
    val keptCount = downloads?.keptCount ?: 0
    val isAllKept = downloads?.canDelete == false && keptCount > 0

    ConfirmDialog(
        title = when {
            count > 0 -> pluralStringResource(TLMR.plurals.delete_downloads_title, count, count)
            isAllKept -> stringResource(TLMR.strings.delete_downloads_none)
            else -> stringResource(MR.strings.action_delete)
        },
        onDismissRequest = onDismissRequest,
        onConfirm = {
            onDismissRequest()
            onConfirm()
        },
        confirmEnabled = !isAllKept,
    ) {
        if (downloads == null) {
            ConfirmDialogText(stringResource(TLMR.strings.downloads_measuring_size))
        } else if (bytes > 0) {
            val size = Formatter.formatShortFileSize(LocalContext.current, bytes)
            ConfirmDialogText(stringResource(TLMR.strings.delete_downloads_frees, size))
        }
        if (!isAllKept) ConfirmDialogText(stringResource(TLMR.strings.delete_downloads_again))
        if (keptCount > 0) ConfirmDialogText(stringResource(TLMR.strings.delete_downloads_kept, keptCount))
    }
}
