package eu.kanade.tachiyomi.ui.storage

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import tachiyomi.domain.category.model.Category

class StorageTitlesTest {

    private data class Row(val id: Long, val category: Long)

    private val categories = listOf(
        category(1),
        category(2),
        category(3, hidden = true),
        category(4, secret = true),
    )

    // 10 is in two categories, 40 in a secret one and a usual one
    private val rows = listOf(Row(10, 1), Row(10, 2), Row(20, 2), Row(30, 3), Row(40, 1), Row(40, 4))

    @Test
    fun `a title in two categories shows in both and once in all`() {
        assertEquals(listOf(10L), titles(selected = 1).shownIds)
        assertEquals(listOf(10L, 20L), titles(selected = 2).shownIds)
        assertEquals(listOf(10L, 20L, 30L), titles().shownIds)
    }

    @Test
    fun `titles of secret categories are left out while locked`() {
        val locked = titles()
        assertEquals(listOf(1L, 2L, 3L), locked.categories.map { it.id })
        assertEquals(listOf(40L), locked.leftOut.map { it.id })

        val unlocked = titles(unlocked = true)
        assertEquals(listOf(10L, 20L, 30L, 40L), unlocked.shownIds)
        assertEquals(emptyList<Row>(), unlocked.leftOut)
    }

    @Test
    fun `titles of hidden categories are left out if those are not wanted`() {
        val titles = titles(hideHidden = true)
        assertEquals(listOf(10L, 20L), titles.shownIds)
        assertEquals(listOf(30L, 40L), titles.leftOut.map { it.id })
    }

    @Test
    fun `a picked category that is gone shows all`() {
        val titles = titles(selected = 4)
        assertNull(titles.selected)
        assertEquals(listOf(10L, 20L, 30L), titles.shownIds)
    }

    private val StorageTitles<Row>.shownIds get() = shown.map { it.id }

    private fun titles(selected: Long = -1, hideHidden: Boolean = false, unlocked: Boolean = false) = storageTitles(
        allCategories = categories,
        rows = rows,
        selectedId = selected,
        hideHidden = hideHidden,
        unlocked = unlocked,
        entryId = Row::id,
        categoryId = Row::category,
    )

    private fun category(id: Long, hidden: Boolean = false, secret: Boolean = false) =
        Category(id = id, name = "$id", order = id, flags = 0, hidden = hidden, secret = secret)
}
