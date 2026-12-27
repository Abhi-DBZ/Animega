package eu.kanade.tachiyomi.data.anilist

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class FindTitleTest {

    private val searched = mutableListOf<String>()

    /** Looks for [titles] in extensions that answer with [answers]. */
    private suspend fun find(titles: List<String>, answers: Map<String, List<Pair<Long, String>>>): Long? {
        val progress = MutableStateFlow(SearchProgress(emptyList(), isFinished = false))
        return findTitle(titles, progress) { name ->
            searched += name
            progress.value = SearchProgress(answers[name].orEmpty(), isFinished = true)
        }
    }

    @Test
    fun `opens the result with the same title`() = runTest {
        val answers = mapOf("Blue Box" to listOf(1L to "Blue Box Season 2", 2L to "BLUE BOX (Dub)"))
        assertEquals(2L, find(listOf("Blue Box", "Ao no Hako"), answers))
        assertEquals(listOf("Blue Box"), searched)
    }

    @Test
    fun `tries the Japanese name too`() = runTest {
        val answers = mapOf("Blue Box" to listOf(1L to "Blue Lock"), "Ao no Hako" to listOf(2L to "Ao no Hako"))
        assertEquals(2L, find(listOf("Blue Box", "Ao no Hako"), answers))
    }

    @Test
    fun `seasons can be written in two ways`() = runTest {
        val answers = mapOf("Black Clover Season 2" to listOf(1L to "Black Clover", 2L to "Black Clover 2nd Season"))
        assertEquals(2L, find(listOf("Black Clover Season 2"), answers))
    }

    @Test
    fun `a missing season shows the earlier ones without opening them`() = runTest {
        val answers = mapOf("Blue Box" to listOf(1L to "Blue Box"))
        assertNull(find(listOf("Blue Box Season 2"), answers))
        assertEquals(listOf("Blue Box Season 2", "Blue Box"), searched)
    }

    @Test
    fun `goes back to the name that found something`() = runTest {
        val answers = mapOf("Blue Box" to listOf(1L to "Blue Box Movie"))
        assertNull(find(listOf("Blue Box", "Ao no Hako"), answers))
        assertEquals("Blue Box", searched.last())
    }

    @Test
    fun `an extension that never answers doesn't block`() = runTest {
        val progress = MutableStateFlow(SearchProgress(emptyList(), isFinished = false))
        assertNull(findTitle(listOf("Blue Box"), progress) {})
    }

    @Test
    fun `leaves out the season only`() {
        assertEquals("Mushoku Tensei", withoutSeason("Mushoku Tensei: Season 2 Part 2"))
        assertEquals("Attack on Titan", withoutSeason("Attack on Titan Final Season"))
        assertEquals("Blue Box", withoutSeason("Blue Box"))
    }
}
