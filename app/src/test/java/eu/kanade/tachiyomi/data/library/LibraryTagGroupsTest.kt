package eu.kanade.tachiyomi.data.library

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class LibraryTagGroupsTest {

    private data class Row(val id: Long, val tags: List<String>?)

    private val rows = listOf(
        Row(1, listOf("Action", "Drama")),
        Row(2, listOf("Action")),
        Row(3, listOf("Action")),
        Row(4, listOf("Action", "Drama")),
        Row(5, listOf("Drama")),
        Row(6, null),
        // In two categories, which doesn't make it two titles
        Row(5, listOf("Drama")),
    )

    @Test
    fun `a tag has the titles with it`() {
        assertEquals(listOf(1L, 2L, 3L, 4L), group("Action"))
    }

    @Test
    fun `titles without a tag of their own group are in the last group`() {
        assertEquals(listOf(5L, 6L), group("Ungrouped"))
    }

    private fun group(name: String): List<Long> {
        return rows.inTagGroup(name.hashCode().toLong(), entryId = { it.id }, tags = { it.tags })
            .map { it.id }
            .distinct()
    }
}
