package eu.kanade.domain.ui.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class HomeSectionTest {

    @Test
    fun `the default order and parts are used until something is chosen`() {
        val choices = parseHomeSections("")

        assertEquals(HomeSection.entries.toList(), choices.map { it.section })
        assertEquals(
            listOf(HomeSection.LibraryUpdates, HomeSection.History),
            choices.filterNot { it.isShown }.map { it.section },
        )
    }

    @Test
    fun `reads what was saved`() {
        val choices = parseHomeSections("")
            .move(index = 0, offset = 1)
            .map { if (it.section == HomeSection.ComingSoon) it.copy(isShown = false) else it }

        assertEquals(HomeSection.NewEpisodes, choices.first().section)
        assertEquals(choices, parseHomeSections(choices.toPreference()))
    }

    @Test
    fun `a new part comes behind the one it follows by default`() {
        val choices = parseHomeSections("TrendingManga,-Calendar,KeepGoing,Unknown")

        assertEquals(
            listOf(
                HomeSection.TrendingManga,
                HomeSection.Calendar,
                HomeSection.Suggestions,
                HomeSection.ComingSoon,
                HomeSection.KeepGoing,
                HomeSection.NewEpisodes,
                HomeSection.NewChapters,
                HomeSection.LibraryUpdates,
                HomeSection.History,
                HomeSection.TrendingAnime,
            ),
            choices.map { it.section },
        )
        assertEquals(
            listOf(HomeSection.Calendar, HomeSection.LibraryUpdates, HomeSection.History),
            choices.filterNot { it.isShown }.map { it.section },
        )
    }

    @Test
    fun `nothing moves past the ends`() {
        val choices = parseHomeSections("")

        assertEquals(choices, choices.move(index = 0, offset = -1))
        assertEquals(choices, choices.move(index = choices.lastIndex, offset = 1))
    }
}
