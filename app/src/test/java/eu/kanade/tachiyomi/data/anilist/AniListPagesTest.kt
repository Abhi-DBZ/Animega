package eu.kanade.tachiyomi.data.anilist

import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class AniListPagesTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `reads everything about a title`() {
        val info = parseAniListInfo(
            json,
            """
                {"data": {"Media": {
                  "id": 5,
                  "type": "ANIME",
                  "format": "TV",
                  "isAdult": false,
                  "title": {"romaji": "Ao no Hako", "english": "Blue Box"},
                  "coverImage": {"extraLarge": "https://example.com/5.jpg"},
                  "startDate": {"year": 2027, "month": 1, "day": 10},
                  "status": "NOT_YET_RELEASED",
                  "episodes": 12,
                  "chapters": null,
                  "description": "First line.<br><br>\nSecond &amp; <i>last</i> line.",
                  "genres": ["Romance"],
                  "studios": {"nodes": [{"name": "Studio"}]},
                  "trailer": {"id": "abc", "site": "youtube"},
                  "nextAiringEpisode": null,
                  "relations": {"edges": [
                    {"relationType": "PREQUEL", "node": {"id": 4, "type": "ANIME", "title": {"romaji": "Before"}}},
                    {"relationType": "SOURCE", "node": {"id": 3, "format": "NOVEL", "title": {"romaji": "Novel"}}},
                    {"relationType": "CHARACTER", "node": {"id": 2, "title": {"romaji": "Other"}}}
                  ]}
                }}}
            """.trimIndent(),
        )

        assertEquals("Blue Box", info.media.title)
        assertFalse(info.isReleased)
        assertEquals("Studio", info.studio)
        assertEquals("https://www.youtube.com/watch?v=abc", info.trailerUrl)
        assertEquals("First line.\n\nSecond & last line.", info.description)
        assertEquals(listOf("Prequel" to 4L), info.related.map { (relation, item) -> relation to item.id })
    }

    @Test
    fun `a title with little known about it has no empty parts`() {
        val info = parseAniListInfo(json, """{"data": {"Media": {"id": 5, "title": {}, "description": "<br>"}}}""")

        assertNull(info.studio)
        assertNull(info.trailerUrl)
        assertNull(info.description)
        assertEquals(0, info.related.size)
    }

    @Test
    fun `joins the pages of a week`() {
        fun episode(id: Int, isAdult: Boolean = false) =
            """{"episode": 1, "airingAt": 100, "media": {"id": $id, "isAdult": $isAdult, "title": {}}}"""

        val episodes = parseAiringEpisodes(
            json,
            """
                {"data": {
                  "p0": {"airingSchedules": [${episode(1)}, ${episode(2)}]},
                  "p1": {"airingSchedules": [${episode(2)}, ${episode(3, isAdult = true)}, ${episode(4)}]}
                }}
            """.trimIndent(),
        )

        assertEquals(listOf(1L, 2L, 4L), episodes.map { it.media.id })
    }

    @Test
    fun `suggests only titles of the same kind`() {
        val suggestions = parseSuggestions(
            json,
            """
                {"data": {"Media": {"recommendations": {"nodes": [
                  {"mediaRecommendation": {"id": 1, "type": "ANIME", "isAdult": false, "title": {}}},
                  {"mediaRecommendation": null},
                  {"mediaRecommendation": {"id": 2, "type": "ANIME", "isAdult": true, "title": {}}},
                  {"mediaRecommendation": {"id": 3, "type": "MANGA", "isAdult": false, "title": {}}},
                  {"mediaRecommendation": {"id": 1, "type": "ANIME", "isAdult": false, "title": {}}}
                ]}}}}
            """.trimIndent(),
            isAnime = true,
        )

        assertEquals(listOf(1L), suggestions.map { it.id })
    }

    @Test
    fun `reads a page of a genre`() {
        fun page(hasNextPage: String) = parseGenrePage(
            json,
            """
                {"data": {"Page": {
                  "pageInfo": {"hasNextPage": $hasNextPage},
                  "media": [{"id": 7, "title": {"romaji": "Ao no Hako"}}]
                }}}
            """.trimIndent(),
        )

        assertEquals(listOf(7L), page("true").media.map { it.id })
        assertEquals(true, page("true").hasMore)
        assertFalse(page("false").hasMore)
        assertFalse(page("null").hasMore)
    }
}
