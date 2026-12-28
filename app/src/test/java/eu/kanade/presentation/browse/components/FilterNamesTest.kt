package eu.kanade.presentation.browse.components

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class FilterNamesTest {

    @Test
    fun `the words all filters start with are left out`() {
        assertEquals("Genre", filterName("Browse by Genre"))
        assertEquals("Season of Year", filterName("Season of Year"))
        assertEquals("Browse by", filterName("Browse by"))
    }

    @Test
    fun `only placeholders stand for any option`() {
        val placeholders = listOf("<select>", "<Any>", " ", "Action", "Select", "<3").filter(::isPlaceholderOption)

        assertEquals(listOf("<select>", "<Any>", " "), placeholders)
    }
}
