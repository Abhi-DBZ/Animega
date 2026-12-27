package eu.kanade.tachiyomi.data.anilist

import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class AniListLookupTest {

    private val json = Json { ignoreUnknownKeys = true }

    private fun title(id: Long, name: String, vararg synonyms: String) =
        AniListTitle(id = id, titles = AniListTitle.Titles(romaji = name), synonyms = synonyms.toList())

    @Test
    fun `signs, case and source tags don't matter`() {
        assertEquals(plainTitle("[Oshi no Ko]"), plainTitle("Oshi No Ko (Dub)"))
        assertEquals(1L, listOf(title(1, "Re:ZERO")).clearMatch("re zero")?.id)
    }

    @Test
    fun `another season is no match`() {
        assertNull(listOf(title(1, "Solo Leveling")).clearMatch("Solo Leveling Season 2"))
    }

    @Test
    fun `an official title wins over a synonym`() {
        val results = listOf(title(1, "Golden Kamuy OVA", "Monster"), title(2, "MONSTER"))
        assertEquals(2L, results.clearMatch("Monster")?.id)
    }

    @Test
    fun `two equal titles are not clear`() {
        val results = listOf(title(1, "Hunter x Hunter"), title(2, "Hunter x Hunter"))
        assertNull(results.clearMatch("Hunter x Hunter"))
    }

    @Test
    fun `titles without letters match nothing`() {
        assertNull(listOf(title(1, "!!!")).clearMatch("???"))
    }

    @Test
    fun `reads a search answer`() {
        val answer = """
            {"data": {"t0": {"media": [{
              "id": 21,
              "title": {"romaji": "ONE PIECE", "english": "One Piece", "native": null},
              "synonyms": ["OP"],
              "format": "TV",
              "episodes": null,
              "chapters": null,
              "coverImage": {"large": "https://example.com/21.jpg"},
              "startDate": {"year": 1999},
              "nextAiringEpisode": {"episode": 1150, "airingAt": 1798368000}
            }]}, "t1": {"media": []}}}
        """.trimIndent()

        val data = json.decodeFromString<AniListSearchAnswer>(answer).data

        val match = data.getValue("t0").media.single()
        assertEquals("One Piece", match.title)
        assertEquals(1999, match.year)
        assertEquals(1150, match.nextAiringEpisode?.episode)
        assertTrue(data.getValue("t1").media.isEmpty())
    }

    @Test
    fun `a search shows what contains the text first`() {
        val answer = """
            {"data": {"manga": {"media": []}, "anime": {"media": [
              {"id": 1, "title": {"romaji": "Petit Clover Advance", "english": null}, "averageScore": null},
              {"id": 2, "title": {"romaji": "Black Clover", "english": "Black Clover"}, "format": "TV"}
            ]}}}
        """.trimIndent()

        val results = json.decodeFromString<TitleSearchAnswer>(answer).results("black clov")

        assertEquals(listOf(2L, 1L), results.anime.map { it.id })
        assertTrue(results.manga.isEmpty())
    }

    @Test
    fun `asks for every title once`() {
        val query = aniListSearchQuery(count = 2, isAnime = false, airingOnly = false)
        assertTrue("query(\$t0: String, \$t1: String)" in query)
        assertTrue("t1: Page(perPage: 6) { media(search: \$t1, type: MANGA, format_not: NOVEL) { ...Item } }" in query)
    }
}
