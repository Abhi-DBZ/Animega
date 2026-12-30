package eu.kanade.domain.ui.model

import eu.kanade.tachiyomi.ui.home.TopLevelRoute
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class BarTabsTest {

    private fun tabs(
        chosen: Set<String> = emptySet(),
        navStyle: NavStyle = NavStyle.MOVE_UPDATES_AND_HISTORY_TO_MORE,
        showHome: Boolean = true,
        showUpdates: Boolean = true,
        showHistory: Boolean = true,
    ) = barTabs(chosen, navStyle, showHome, showUpdates, showHistory)

    @Test
    fun `the older settings decide until the tabs are changed`() {
        tabs() shouldBe BarTabs(
            inBar = listOf(
                TopLevelRoute.Home,
                TopLevelRoute.AnimeLibrary,
                TopLevelRoute.MangaLibrary,
                TopLevelRoute.Browse,
                TopLevelRoute.More,
            ),
            inMore = listOf(TopLevelRoute.Updates, TopLevelRoute.History),
        )
        tabs(navStyle = NavStyle.MOVE_MANGA_TO_MORE).inMore shouldBe listOf(TopLevelRoute.MangaLibrary)
    }

    @Test
    fun `a tab that was hidden is in More`() {
        tabs(navStyle = NavStyle.SHOW_ALL_TABS, showHome = false, showUpdates = false).inMore shouldBe
            listOf(TopLevelRoute.Home, TopLevelRoute.Updates)
    }

    @Test
    fun `the chosen tabs replace the older settings`() {
        val tabs = tabs(chosen = setOf("UPDATES"), showUpdates = false)

        tabs.inBar shouldBe listOf(TopLevelRoute.AnimeLibrary, TopLevelRoute.Updates, TopLevelRoute.More)
        tabs.inMore shouldBe
            listOf(TopLevelRoute.Home, TopLevelRoute.MangaLibrary, TopLevelRoute.History, TopLevelRoute.Browse)
    }
}
