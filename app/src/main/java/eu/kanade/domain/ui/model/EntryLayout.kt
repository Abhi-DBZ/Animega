package eu.kanade.domain.ui.model

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import dev.icerock.moko.resources.StringResource
import mihon.app.di.appGraph
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.util.collectAsState

/** The look of the anime and manga pages. */
enum class EntryLayout(val titleRes: StringResource) {
    NEW(TLMR.strings.entry_layout_new),
    CLASSIC(TLMR.strings.entry_layout_classic),
}

@Composable
fun isModernEntryLayout(): Boolean =
    LocalContext.current.appGraph.uiPreferences.entryLayout.collectAsState().value == EntryLayout.NEW
