package eu.kanade.presentation.browse.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import eu.kanade.presentation.components.FloatingSearchBar
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Refresh
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource

/**
 * Searches several sources at once. It's open from the start, as its page is there for nothing else.
 *
 * @param opensKeyboard false for a page that searches for something by itself.
 */
@Composable
internal fun GlobalSearchBar(
    searchQuery: String?,
    onSearchQueryChange: (String?) -> Unit,
    onSearch: (String) -> Unit,
    navigateUp: () -> Unit,
    canRefresh: Boolean,
    onRefresh: () -> Unit,
    opensKeyboard: Boolean = true,
) {
    FloatingSearchBar(
        searchQuery = searchQuery.orEmpty(),
        onSearchQueryChange = onSearchQueryChange,
        onSearch = onSearch,
        onClose = navigateUp,
        opensKeyboard = opensKeyboard,
        sideButton = {
            FloatingBar {
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.size(SourceActionBarHeight),
                    enabled = canRefresh,
                ) {
                    Icon(
                        imageVector = MaterialSymbols.Rounded.Refresh,
                        contentDescription = stringResource(MR.strings.action_webview_refresh),
                    )
                }
            }
        },
    )
}
