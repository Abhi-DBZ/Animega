package eu.kanade.domain.ui.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class RecentSearchesTest {

    @Test
    fun `a search from before moves to the front`() {
        val searches = listOf("one", "two", "three")
        assertEquals(listOf("Two", "one", "three"), searches.withRecentSearch(" Two "))
    }

    @Test
    fun `only the last ones are kept`() {
        val searches = (1..20).fold(emptyList<String>()) { list, number -> list.withRecentSearch("search $number") }
        assertEquals(10, searches.size)
        assertEquals("search 20", searches.first())
    }

    @Test
    fun `they are the same after saving`() {
        val searches = listOf("one piece", "two")
        assertEquals(searches, parseRecentSearches(searches.toRecentSearchesPreference()))
        assertEquals(emptyList<String>(), parseRecentSearches(""))
        assertEquals(listOf("two"), searches.withoutRecentSearch("One Piece"))
    }
}
