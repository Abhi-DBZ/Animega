package eu.kanade.tachiyomi.data.anilist

import android.content.Context
import android.util.LruCache
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.data.home.AniListMedia
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import tachiyomi.core.common.util.lang.withIOContext
import java.io.File
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

/** What the app's own pages about titles of AniList show. Needs no account. */
@Inject
@SingleIn(AppScope::class)
class AniListPages(
    context: Context,
    private val requests: AniListRequests,
    private val lookup: AniListLookup,
    private val json: Json,
) {

    private val titles = LruCache<Long, Loaded<AniListInfo>>(MAX_KEPT_TITLES)
    private val weekFile = File(context.cacheDir, "anilist_week.json")
    private val suggestionsFile = File(context.cacheDir, "anilist_suggestions.json")

    /**
     * Everything about the anime or manga with this [id] on AniList. What was loaded a short while ago is used again
     * unless [forceRefresh], and what is older if AniList can't be asked.
     */
    suspend fun title(id: Long, forceRefresh: Boolean = false): AniListInfo {
        val known = titles.get(id)
        if (known != null && !forceRefresh && known.isRecent()) return known.value
        return try {
            val info = parseAniListInfo(json, requests.post(TITLE_QUERY, buildJsonObject { put("id", id) }))
            titles.put(id, Loaded(info, System.currentTimeMillis()))
            info
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            known?.value ?: throw e
        }
    }

    /** All episodes that air between two times in seconds since 1970, in this order. Keeps them like [title] does. */
    suspend fun airing(from: Long, until: Long): List<AiringEpisode> = withIOContext {
        val known = runCatching { json.decodeFromString<Loaded<List<AiringEpisode>>>(weekFile.readText()) }.getOrNull()
        // They start at midnight, so the ones from yesterday are missing the last day
        val isSameWeek = known?.value?.lastOrNull()?.let { until - it.airingAt < SECONDS_PER_DAY } ?: false
        if (known != null && isSameWeek && known.isRecent()) return@withIOContext known.value
        try {
            val episodes = loadAiring(from, until)
            weekFile.writeText(json.encodeToString(Loaded(episodes, System.currentTimeMillis())))
            episodes
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            known?.value?.filter { it.airingAt > from }?.ifEmpty { null } ?: throw e
        }
    }

    private suspend fun loadAiring(from: Long, until: Long): List<AiringEpisode> {
        val variables = buildJsonObject {
            put("from", from)
            put("until", until)
        }
        val answers = mutableListOf<String>()
        for (firstPage in 1..MAX_AIRING_PAGES step AIRING_PAGES) {
            answers += requests.post(airingQuery(firstPage), variables, cost = AIRING_PAGES)
            if (!hasMoreEpisodes(json, answers.last())) break
        }
        return answers.flatMap { parseAiringEpisodes(json, it) }.distinctBy { it.media.id to it.episode }
    }

    /**
     * What people who like the anime or manga called [title] like too, the most recommended first. Empty if AniList
     * doesn't know it. Keeps the answers for a day, and longer if AniList can't be asked.
     */
    suspend fun suggestions(title: String, isAnime: Boolean): List<AniListMedia> = withIOContext {
        val saved = runCatching {
            json.decodeFromString<Map<String, Loaded<List<AniListMedia>>>>(suggestionsFile.readText())
        }.getOrDefault(emptyMap())
        val key = "${if (isAnime) "anime" else "manga"}:$title"
        val known = saved[key]
        if (known != null && known.isRecent(SUGGESTIONS_RECENT)) return@withIOContext known.value
        try {
            val suggestions = loadSuggestions(title, isAnime)
            val kept = (saved + (key to Loaded(suggestions, System.currentTimeMillis()))).entries
                .sortedByDescending { it.value.at }
                .take(MAX_KEPT_SUGGESTIONS)
                .associate { it.key to it.value }
            suggestionsFile.writeText(json.encodeToString(kept))
            suggestions
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            known?.value ?: throw e
        }
    }

    private suspend fun loadSuggestions(title: String, isAnime: Boolean): List<AniListMedia> {
        val id = lookup.search(listOf(title), isAnime).single().clearMatch(title)?.id ?: return emptyList()
        val answer = requests.post(SUGGESTIONS_QUERY, buildJsonObject { put("id", id) }, isBackground = true)
        return parseSuggestions(json, answer, isAnime)
    }

    /** One page of the most popular anime or manga of a [genre]. The first [page] is 1. */
    suspend fun genre(genre: String, isAnime: Boolean, page: Int): AniListGenrePage {
        val variables = buildJsonObject {
            put("genre", genre)
            put("page", page)
        }
        return parseGenrePage(json, requests.post(genreQuery(isAnime), variables))
    }
}

/** @property hasMore whether there is another page behind this one. */
data class AniListGenrePage(val media: List<AniListMedia>, val hasMore: Boolean)

/** @property at when it was loaded, in milliseconds since 1970. */
@Serializable
private class Loaded<T>(val value: T, val at: Long) {
    fun isRecent(duration: Duration = RECENT) = System.currentTimeMillis() - at in 0..duration.inWholeMilliseconds
}

private const val MAX_KEPT_TITLES = 50
private const val SECONDS_PER_DAY = 24 * 60 * 60
private const val MAX_KEPT_SUGGESTIONS = 20
private val RECENT = 1.hours
private val SUGGESTIONS_RECENT = 1.days

/** Whether the last page of [answer] is full, so there may be another one. */
internal fun hasMoreEpisodes(json: Json, answer: String): Boolean {
    return json.decodeFromString<AiringAnswer>(answer).data.values.last().airingSchedules.size == AIRING_PAGE_SIZE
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

/** The recommended titles of the same kind that may be shown. */
internal fun parseSuggestions(json: Json, answer: String, isAnime: Boolean): List<AniListMedia> {
    return json.decodeFromString<SuggestionsAnswer>(answer).data.media.recommendations.nodes
        .mapNotNull { it.mediaRecommendation }
        .filter { it.type == if (isAnime) "ANIME" else "MANGA" }
        .filterNot { it.isAdult == true || it.format == "NOVEL" }
        .distinctBy { it.id }
}

internal fun parseGenrePage(json: Json, answer: String): AniListGenrePage {
    val page = json.decodeFromString<GenreAnswer>(answer).data.page
    return AniListGenrePage(page.media, hasMore = page.pageInfo.hasNextPage == true)
}

@Serializable
private data class SuggestionsAnswer(val data: Data) {
    @Serializable
    data class Data(@SerialName("Media") val media: Media)

    @Serializable
    data class Media(val recommendations: Recommendations)

    @Serializable
    data class Recommendations(val nodes: List<Node>)

    @Serializable
    data class Node(val mediaRecommendation: AniListMedia? = null)
}

@Serializable
private data class GenreAnswer(val data: Data) {
    @Serializable
    data class Data(@SerialName("Page") val page: Page)

    @Serializable
    data class Page(val pageInfo: PageInfo, val media: List<AniListMedia>)

    @Serializable
    data class PageInfo(val hasNextPage: Boolean? = null)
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

private val SUGGESTIONS_QUERY = """
    query(${"$"}id: Int) {
      Media(id: ${"$"}id) {
        recommendations(sort: RATING_DESC, perPage: 25) {
          nodes {
            mediaRecommendation {
              id
              type
              format
              isAdult
              title { romaji english }
              coverImage { extraLarge }
              startDate { year month }
            }
          }
        }
      }
    }
""".trimIndent()

internal fun genreQuery(isAnime: Boolean): String {
    val type = if (isAnime) "type: ANIME" else "type: MANGA, format_not: NOVEL"
    return """
        query(${"$"}genre: String, ${"$"}page: Int) {
          Page(page: ${"$"}page, perPage: 30) {
            pageInfo { hasNextPage }
            media(genre: ${"$"}genre, $type, sort: POPULARITY_DESC, isAdult: false) {
              id
              type
              title { romaji english }
              coverImage { extraLarge }
              startDate { year month }
            }
          }
        }
    """.trimIndent()
}

/** AniList counts each page as a request. A normal week has a bit more than 100 episodes, a busy one about 200. */
private const val AIRING_PAGES = 3
private const val MAX_AIRING_PAGES = 6
private const val AIRING_PAGE_SIZE = 50

internal fun airingQuery(firstPage: Int): String {
    val pages = List(AIRING_PAGES) {
        "p$it: Page(page: ${firstPage + it}, perPage: $AIRING_PAGE_SIZE) { ...Episodes }"
    }
    return "query(\$from: Int, \$until: Int) { ${pages.joinToString(" ")} } $EPISODES_FRAGMENT"
}

private val EPISODES_FRAGMENT = """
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
