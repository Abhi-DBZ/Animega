package eu.kanade.presentation.entries.components

import eu.kanade.presentation.entries.EntryScreenItem
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ItemHeaderPositionTest {

    @Test
    fun `the heading is not gone while it is below the toolbar`() {
        assertFalse(isItemHeaderGone(EntryScreenItem.ACTION_ROW, headerBottom = 900, toolbarHeight = 200))
    }

    @Test
    fun `the heading is gone once the toolbar covers it`() {
        assertTrue(isItemHeaderGone(EntryScreenItem.ITEM_HEADER, headerBottom = 200, toolbarHeight = 200))
    }

    @Test
    fun `the heading is not gone while it is still further down`() {
        val above = listOf(
            EntryScreenItem.INFO_BOX,
            EntryScreenItem.DESCRIPTION_WITH_TAG,
            EntryScreenItem.RELATED_MANGAS,
            "cast_row",
            "divider_related_animes_top",
        )
        above.forEach { assertFalse(isItemHeaderGone(it, headerBottom = null, toolbarHeight = 200)) }
    }

    @Test
    fun `the heading is gone when the list starts with an episode or a season`() {
        listOf("episode-12", "chapter-3", "missing-count-4-5", EntryScreenItem.AIRING_TIME, Any())
            .forEach { assertTrue(isItemHeaderGone(it, headerBottom = null, toolbarHeight = 200)) }
    }

    @Test
    fun `an empty list has no heading that is gone`() {
        assertFalse(isItemHeaderGone(firstKey = null, headerBottom = null, toolbarHeight = 200))
    }
}
