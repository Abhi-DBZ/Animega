package eu.kanade.tachiyomi.data.anilist

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.data.home.AniListMedia
import eu.kanade.tachiyomi.data.home.AniListPage
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.network.POST
import eu.kanade.tachiyomi.network.awaitSuccess
import eu.kanade.tachiyomi.network.jsonMime
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import okhttp3.RequestBody.Companion.toRequestBody
import tachiyomi.core.common.util.lang.withIOContext

/** Finds anime and manga by name on AniList, which needs no account. Doesn't wait behind [AniListLookup]. */
@Inject
class TitleSearch(
    private val network: NetworkHelper,
    private val json: Json,
) {

    suspend fun find(text: String): TitleSearchResults = withIOContext {
        val body = buildJsonObject {
            put("query", QUERY)
            putJsonObject("variables") { put("text", text) }
        }.toString().toRequestBody(jsonMime)
        val answer = network.client.newCall(POST("https://graphql.anilist.co", body = body))
            .awaitSuccess()
            .use { it.body.string() }
        json.decodeFromString<TitleSearchAnswer>(answer).results(text)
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
