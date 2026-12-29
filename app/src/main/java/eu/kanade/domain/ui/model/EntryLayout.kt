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

/** What the new layout has at its top. */
enum class EntryHeader(val titleRes: StringResource) {
    /** The cover as a card in front of blurred artwork. */
    CARD(TLMR.strings.entry_header_card),

    /** The cover fills the width, with the title on it. */
    ARTWORK(TLMR.strings.entry_header_artwork),
}

@Composable
fun isModernEntryLayout(): Boolean =
    LocalContext.current.appGraph.uiPreferences.entryLayout.collectAsState().value == EntryLayout.NEW

@Composable
fun rememberEntryHeader(): EntryHeader =
    LocalContext.current.appGraph.uiPreferences.entryHeader.collectAsState().value
