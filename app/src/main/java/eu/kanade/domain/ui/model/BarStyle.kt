package eu.kanade.domain.ui.model

import dev.icerock.moko.resources.StringResource
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR

/**
 * How the bar with the main tabs looks on phones.
 *
 * @property menuOnTop the menu of the library is in its toolbar, as the bar has no room for it.
 * @property filterOnTop the same for its filter.
 * @property alwaysHasSearch has a button for the search on every tab, not only in the library.
 */
enum class BarStyle(
    val titleRes: StringResource,
    val summaryRes: StringResource,
    val menuOnTop: Boolean = false,
    val filterOnTop: Boolean = false,
    val alwaysHasSearch: Boolean = false,
) {
    DEFAULT(MR.strings.label_default, TLMR.strings.bar_style_default_summary),
    FOLDING(TLMR.strings.bar_style_folding, TLMR.strings.bar_style_folding_summary),
    ONE_PANEL(TLMR.strings.bar_style_one_panel, TLMR.strings.bar_style_one_panel_summary),
    ONE_ROW(TLMR.strings.bar_style_one_row, TLMR.strings.bar_style_one_row_summary, menuOnTop = true),
    SLIM(TLMR.strings.bar_style_slim, TLMR.strings.bar_style_slim_summary),
    PILL(
        titleRes = TLMR.strings.bar_style_pill,
        summaryRes = TLMR.strings.bar_style_pill_summary,
        menuOnTop = true,
        filterOnTop = true,
        alwaysHasSearch = true,
    ),
    MIDDLE_SEARCH(
        titleRes = TLMR.strings.bar_style_middle_search,
        summaryRes = TLMR.strings.bar_style_middle_search_summary,
        menuOnTop = true,
        filterOnTop = true,
        alwaysHasSearch = true,
    ),
    SIDE_BUTTONS(
        titleRes = TLMR.strings.bar_style_side_buttons,
        summaryRes = TLMR.strings.bar_style_side_buttons_summary,
        menuOnTop = true,
    ),
    ;

    /** Whether every tab can have its name in the bar, not only the open one. */
    fun hasRoomForNames(tabCount: Int): Boolean = this != ONE_ROW && this != PILL && tabCount <= MAX_NAMED_TABS

    companion object {
        /** How many tabs have room for their names below their icons. */
        const val MAX_NAMED_TABS = 5
    }
}
