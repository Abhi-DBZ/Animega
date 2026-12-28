package eu.kanade.presentation.entries.manga

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import eu.kanade.presentation.entries.components.DuplicateEntrySheet

@Composable
fun DuplicateMangaDialog(
    onDismissRequest: () -> Unit,
    onConfirm: () -> Unit,
    onOpenManga: () -> Unit,
    onMigrate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DuplicateEntrySheet(
        onDismissRequest = onDismissRequest,
        onOpen = onOpenManga,
        onMigrate = onMigrate,
        onAdd = onConfirm,
        modifier = modifier,
    )
}
