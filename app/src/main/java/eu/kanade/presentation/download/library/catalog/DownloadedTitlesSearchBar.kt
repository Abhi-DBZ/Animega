package eu.kanade.presentation.download.library.catalog

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import eu.kanade.presentation.components.SearchToolbar
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
internal fun DownloadedTitlesSearchBar(
    query: String?,
    onQueryChange: (String?) -> Unit,
    onNavigateUp: () -> Unit,
    menu: @Composable () -> Unit,
) {
    SearchToolbar(
        searchQuery = query,
        onChangeSearchQuery = onQueryChange,
        titleContent = { Text(stringResource(TLMR.strings.downloads_library_title)) },
        navigateUp = onNavigateUp,
        actions = { menu() },
    )
}
