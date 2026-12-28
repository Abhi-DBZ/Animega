package eu.kanade.presentation.browse

import androidx.compose.runtime.Composable
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.CollectionsBookmark
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.Badge
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun InLibraryBadge(enabled: Boolean) {
    if (enabled) {
        Badge(
            imageVector = MaterialSymbols.Rounded.CollectionsBookmark,
        )
    }
}

/** Says it in words, for the wider covers in search. */
@Composable
fun InLibraryLabel(enabled: Boolean) {
    if (enabled) Badge(text = stringResource(MR.strings.in_library))
}
