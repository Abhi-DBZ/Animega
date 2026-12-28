package eu.kanade.presentation.entries.anime

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import eu.kanade.presentation.entries.components.DuplicateEntrySheet

@Composable
fun DuplicateAnimeDialog(
    onDismissRequest: () -> Unit,
    onConfirm: () -> Unit,
    onOpenAnime: () -> Unit,
    onMigrate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DuplicateEntrySheet(
        onDismissRequest = onDismissRequest,
        onOpen = onOpenAnime,
        onMigrate = onMigrate,
        onAdd = onConfirm,
        modifier = modifier,
    )
}
