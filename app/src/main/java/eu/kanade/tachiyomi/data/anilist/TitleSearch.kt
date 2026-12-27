package eu.kanade.tachiyomi.data.anilist

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.data.home.AniListMedia
import eu.kanade.tachiyomi.data.home.AniListPage
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** Finds anime and manga by name on AniList, which needs no account. */
@Inject
class TitleSearch(
    private val requests: AniListRequests,
    private val json: Json,
) {

    suspend fun find(text: String): TitleSearchResults {
        val answer = requests.post(QUERY, buildJsonObject { put("text", text) }, cost = 2)
        return json.decodeFromString<TitleSearchAnswer>(answer).results(text)
    }
}

data class TitleSearchResults(val anime: List<AniListMedia>, val manga: List<AniListMedia>)

@Serializable
internal data class TitleSearchAnswer(private val data: Data) {

    @Serializable
    data class Data(val anime: AniListPage, val manga: AniListPage)

    /** AniList also finds what only sounds alike, sometimes first. What really contains [text] is moved up. */
    fun results(text: String) = TitleSearchResults(
        anime = data.anime.media.sortedByDescending { it.contains(text) },
        manga = data.manga.media.sortedByDescending { it.contains(text) },
    )

    private fun AniListMedia.contains(text: String) = allTitles.any { plainTitle(it).contains(plainTitle(text)) }
}

private val QUERY = """
    query(${"$"}text: String) {
      anime: Page(perPage: 15) {
        media(search: ${"$"}text, type: ANIME, sort: SEARCH_MATCH, isAdult: false) { ...Item }
      }
      manga: Page(perPage: 15) {
        media(search: ${"$"}text, type: MANGA, format_not: NOVEL, sort: SEARCH_MATCH, isAdult: false) { ...Item }
      }
    }
    fragment Item on Media {
      id
      title { romaji english }
      coverImage { extraLarge }
      startDate { year month }
      format
      averageScore
    }
""".trimIndent()
