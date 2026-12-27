package eu.kanade.tachiyomi.data.home

import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class AniListChartsTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `reads an answer with missing values`() {
        val answer = """
            {"data": {
              "trendingAnime": {"media": [{
                "id": 1,
                "title": {"romaji": "Ao no Hako", "english": "Blue Box"},
                "coverImage": {"extraLarge": "https://example.com/1.jpg"},
                "bannerImage": null,
                "startDate": {"year": 2026, "month": 10},
                "nextAiringEpisode": {"episode": 8, "airingAt": 1798368000}
              }]},
              "upcomingAnime": {"media": []},
              "trendingManga": {"media": [{
                "id": 2,
                "title": {"romaji": "Osoraku", "english": null},
                "coverImage": null,
                "bannerImage": null,
                "startDate": {"year": null, "month": null},
                "nextAiringEpisode": null
              }]}
            }}
        """.trimIndent()

        val charts = parseAniListCharts(json, answer)

        val anime = charts.trendingAnime.single()
        assertEquals("Blue Box", anime.title)
        assertEquals(listOf("Blue Box", "Ao no Hako"), anime.allTitles)
        assertEquals(8, anime.nextAiringEpisode?.episode)
        assertEquals(emptyList<AniListMedia>(), charts.upcomingAnime)
        val manga = charts.trendingManga.single()
        assertEquals("Osoraku", manga.title)
        assertNull(manga.coverUrl)
    }
}
