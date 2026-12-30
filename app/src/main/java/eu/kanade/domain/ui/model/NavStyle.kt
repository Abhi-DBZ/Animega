package eu.kanade.domain.ui.model

/**
 * What the user chose before every tab got a switch of its own. Only read until they change the tabs, see [barTabs].
 *
 * @property moreTabs the tabs that are opened from the More tab instead of the bar.
 */
enum class NavStyle(val moreTabs: Set<BarTab>) {
    MOVE_UPDATES_AND_HISTORY_TO_MORE(setOf(BarTab.UPDATES, BarTab.HISTORY)),
    SHOW_ALL_TABS(emptySet()),
    MOVE_MANGA_TO_MORE(setOf(BarTab.MANGA)),
    MOVE_UPDATES_TO_MORE(setOf(BarTab.UPDATES)),
    MOVE_HISTORY_TO_MORE(setOf(BarTab.HISTORY)),
    MOVE_BROWSE_TO_MORE(setOf(BarTab.BROWSE)),
}
