package eu.kanade.tachiyomi.data.anilist

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.data.home.AniListMedia
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.network.POST
import eu.kanade.tachiyomi.network.awaitSuccess
import eu.kanade.tachiyomi.network.jsonMime
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import okhttp3.RequestBody.Companion.toRequestBody
import tachiyomi.core.common.util.lang.withIOContext

/** What the app's own pages about titles of AniList show. Needs no account. */
@Inject
@SingleIn(AppScope::class)
class AniListPages(
    private val network: NetworkHelper,
    private val json: Json,
) {

    /** Everything about the anime or manga with this [id] on AniList. */
    suspend fun title(id: Long): AniListInfo {
        return parseAniListInfo(json, post(TITLE_QUERY, buildJsonObject { put("id", id) }))
    }

    /** All episodes that air between two times in seconds since 1970, in this order. */
    suspend fun airing(from: Long, until: Long): List<AiringEpisode> {
        val variables = buildJsonObject {
            put("from", from)
            put("until", until)
        }
        return parseAiringEpisodes(json, post(AIRING_QUERY, variables))
    }

    private suspend fun post(query: String, variables: JsonObject): String = withIOContext {
        val body = buildJsonObject {
            put("query", query)
            put("variables", variables)
        }.toString().toRequestBody(jsonMime)
        network.client.newCall(POST("https://graphql.anilist.co", body = body))
            .awaitSuccess()
            .use { it.body.string() }
    }
}

internal fun parseAniListInfo(json: Json, answer: String): AniListInfo {
    val media = json.parseToJsonElement(answer).jsonObject.getValue("data").jsonObject.getValue("Media")
    return AniListInfo(media = json.decodeFromJsonElement(media), details = json.decodeFromJsonElement(media))
}

internal fun parseAiringEpisodes(json: Json, answer: String): List<AiringEpisode> {
    return json.decodeFromString<AiringAnswer>(answer).data.values
        .flatMap { it.airingSchedules }
        .filterNot { it.media.isAdult == true }
        // An episode moves to the next page if another one is added in between
        .distinctBy { it.media.id to it.episode }
}

@Serializable
private data class AiringAnswer(val data: Map<String, Page>) {
    @Serializable
    data class Page(val airingSchedules: List<AiringEpisode>)
}

/** @property airingAt in seconds since 1970. */
@Serializable
data class AiringEpisode(val episode: Int, val airingAt: Long, val media: AniListMedia)

data class AniListInfo(val media: AniListMedia, val details: Details) {

    /** False as long as there is nothing to watch or read yet. */
    val isReleased: Boolean get() = details.status != "NOT_YET_RELEASED"

    val studio: String? get() = details.studios?.nodes?.firstOrNull()?.name

    val trailerUrl: String?
        get() = details.trailer?.takeIf { it.site == "youtube" }?.id?.let { "https://www.youtube.com/watch?v=$it" }

    val description: String? get() = details.description?.let(::plainDescription)?.ifEmpty { null }

    /** What it's connected with, each with the kind of the connection. */
    val related: List<Pair<String, AniListMedia>>
        get() = details.relations?.edges.orEmpty()
            .filterNot { it.node.isAdult == true || it.node.format == "NOVEL" || it.relationType in HIDDEN_RELATIONS }
            .map { it.relationType.lowercase().replace('_', ' ').replaceFirstChar(Char::uppercase) to it.node }

    @Serializable
    data class Details(
        val status: String? = null,
        val episodes: Int? = null,
        val chapters: Int? = null,
        val description: String? = null,
        val genres: List<String> = emptyList(),
        val studios: Studios? = null,
        val trailer: Trailer? = null,
        val siteUrl: String? = null,
        val relations: Relations? = null,
    )

    @Serializable
    data class Studios(val nodes: List<Studio> = emptyList())

    @Serializable
    data class Studio(val name: String)

    @Serializable
    data class Trailer(val id: String? = null, val site: String? = null)

    @Serializable
    data class Relations(val edges: List<Relation> = emptyList())

    @Serializable
    data class Relation(@SerialName("relationType") private val kind: String? = null, val node: AniListMedia) {
        val relationType: String get() = kind ?: "OTHER"
    }
}

private val HIDDEN_RELATIONS = setOf("CHARACTER", "OTHER")

private val LINE_BREAK = Regex("""\s*<br\s*/?>\s*""")
private val TAG = Regex("<[^>]+>")
private val MANY_LINES = Regex("""\n{3,}""")
private val ENTITIES = mapOf(
    "&quot;" to "\"",
    "&#039;" to "'",
    "&nbsp;" to " ",
    "&mdash;" to "—",
    "&lt;" to "<",
    "&gt;" to ">",
    "&amp;" to "&",
)

/** AniList writes its descriptions as HTML. */
internal fun plainDescription(html: String): String {
    val text = html.replace(LINE_BREAK, "\n").replace(TAG, "")
    return ENTITIES.entries.fold(text) { result, (entity, sign) -> result.replace(entity, sign) }
        .replace(MANY_LINES, "\n\n")
        .trim()
}

private val TITLE_QUERY = """
    query(${"$"}id: Int) {
      Media(id: ${"$"}id) {
        ...Item
        bannerImage
        status
        episodes
        chapters
        description
        genres
        averageScore
        nextAiringEpisode { episode airingAt }
        studios(isMain: true) { nodes { name } }
        trailer { id site }
        siteUrl
        relations { edges { relationType(version: 2) node { ...Item } } }
      }
    }
    fragment Item on Media {
      id
      type
      format
      isAdult
      title { romaji english }
      coverImage { extraLarge }
      startDate { year month day }
    }
""".trimIndent()

/** A page has up to 50 episodes, and a busy week about 200. */
private const val AIRING_PAGES = 6

private val AIRING_QUERY = """
    query(${"$"}from: Int, ${"$"}until: Int) {
      ${List(AIRING_PAGES) { "p$it: Page(page: ${it + 1}, perPage: 50) { ...Episodes }" }.joinToString("\n      ")}
    }
    fragment Episodes on Page {
      airingSchedules(airingAt_greater: ${"$"}from, airingAt_lesser: ${"$"}until, sort: TIME) {
        episode
        airingAt
        media {
          id
          isAdult
          title { romaji english }
          coverImage { extraLarge }
        }
      }
    }
""".trimIndent()
