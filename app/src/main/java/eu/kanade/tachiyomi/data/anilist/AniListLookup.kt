package eu.kanade.tachiyomi.data.anilist

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.data.home.AniListMedia
import eu.kanade.tachiyomi.network.HttpException
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.network.POST
import eu.kanade.tachiyomi.network.awaitSuccess
import eu.kanade.tachiyomi.network.jsonMime
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.RequestBody.Companion.toRequestBody
import tachiyomi.core.common.util.lang.withIOContext
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

/** Looks things up on AniList, which needs no account. Many titles share one request, as AniList allows only a few. */
@Inject
@SingleIn(AppScope::class)
class AniListLookup(
    private val network: NetworkHelper,
    private val json: Json,
) {

    private val mutex = Mutex()

    /** What AniList finds for each of [titles], in the same order, best result first. */
    suspend fun search(titles: List<String>, isAnime: Boolean, airingOnly: Boolean = false): List<List<AniListTitle>> {
        if (titles.isEmpty()) return emptyList()
        val variables = buildJsonObject { titles.forEachIndexed { index, title -> put("t$index", title) } }
        val answer: AniListSearchAnswer = json.decodeFromString(
            post(aniListSearchQuery(titles.size, isAnime, airingOnly), variables),
        )
        return List(titles.size) { answer.data["t$it"]?.media.orEmpty() }
    }

    /** The next episode of each of the anime [ids] that has one. */
    suspend fun nextEpisodes(ids: List<Long>): Map<Long, AniListMedia.AiringEpisode> {
        if (ids.isEmpty()) return emptyMap()
        val answer: AniListAiringAnswer = json.decodeFromString(
            post(
                "query { Page(perPage: $MAX_IDS) { media(id_in: [${ids.joinToString()}], type: ANIME) " +
                    "{ id nextAiringEpisode { episode airingAt } } } }",
            ),
        )
        return buildMap {
            answer.data.page.media.forEach { media -> media.nextAiringEpisode?.let { put(media.id, it) } }
        }
    }

    /** What a user's profile page shows to everyone. */
    suspend fun user(userId: Long): AniListUser {
        val answer: AniListUserAnswer = json.decodeFromString(
            post(USER_QUERY, buildJsonObject { put("id", userId) }),
        )
        return answer.data.user
    }

    private suspend fun post(query: String, variables: JsonObject? = null): String = withIOContext {
        val body = buildJsonObject {
            put("query", query)
            if (variables != null) put("variables", variables)
        }.toString()
        mutex.withLock {
            try {
                send(body)
            } catch (e: HttpException) {
                if (e.code != TOO_MANY_REQUESTS) throw e
                delay(1.minutes)
                send(body)
            }
        }
    }

    private suspend fun send(body: String): String {
        val answer = network.client
            .newCall(POST("https://graphql.anilist.co", body = body.toRequestBody(jsonMime)))
            .awaitSuccess()
            .use { it.body.string() }
        delay(REQUEST_PAUSE)
        return answer
    }

    companion object {
        /** How many titles and ids fit in one request. */
        const val MAX_TITLES = 10
        const val MAX_IDS = 50

        private const val TOO_MANY_REQUESTS = 429

        /** AniList answers 30 requests a minute. */
        private val REQUEST_PAUSE = 2200.milliseconds
    }
}

internal fun aniListSearchQuery(count: Int, isAnime: Boolean, airingOnly: Boolean): String {
    val filter = when {
        airingOnly -> "type: ANIME, status_in: [RELEASING, NOT_YET_RELEASED]"
        isAnime -> "type: ANIME"
        else -> "type: MANGA, format_not: NOVEL"
    }
    val variables = List(count) { "\$t$it: String" }.joinToString()
    val pages = List(count) { "t$it: Page(perPage: 6) { media(search: \$t$it, $filter) { ...Item } }" }
        .joinToString("\n")
    return """
        query($variables) {
        $pages
        }
        fragment Item on Media {
          id
          title { romaji english native }
          synonyms
          format
          episodes
          chapters
          coverImage { large }
          startDate { year }
          nextAiringEpisode { episode airingAt }
        }
    """.trimIndent()
}

@Serializable
internal data class AniListSearchAnswer(val data: Map<String, Page>) {
    @Serializable
    data class Page(val media: List<AniListTitle>)
}

@Serializable
private data class AniListAiringAnswer(val data: Data) {
    @Serializable
    data class Data(@SerialName("Page") val page: Page)

    @Serializable
    data class Page(val media: List<Media>)

    @Serializable
    data class Media(val id: Long, val nextAiringEpisode: AniListMedia.AiringEpisode? = null)
}

@Serializable
private data class AniListUserAnswer(val data: Data) {
    @Serializable
    data class Data(@SerialName("User") val user: AniListUser)
}

@Serializable
data class AniListTitle(
    val id: Long,
    @SerialName("title") private val titles: Titles,
    private val synonyms: List<String> = emptyList(),
    val format: String? = null,
    val episodes: Long? = null,
    val chapters: Long? = null,
    @SerialName("coverImage") private val cover: Cover? = null,
    private val startDate: AniListMedia.StartDate? = null,
    val nextAiringEpisode: AniListMedia.AiringEpisode? = null,
) {
    val title: String get() = titles.english ?: titles.romaji ?: titles.native.orEmpty()
    val coverUrl: String? get() = cover?.large
    val year: Int? get() = startDate?.year

    /** Whether [name] is one of the official titles. Case, spaces and signs don't count. */
    internal fun hasTitle(name: String) =
        listOfNotNull(titles.english, titles.romaji, titles.native).any { plainTitle(it) == plainTitle(name) }

    internal fun hasSynonym(name: String) = synonyms.any { plainTitle(it) == plainTitle(name) }

    @Serializable
    data class Titles(val romaji: String? = null, val english: String? = null, val native: String? = null)

    @Serializable
    data class Cover(val large: String? = null)
}

/** The one of these results that's surely [name], or null if none or several could be meant. */
internal fun List<AniListTitle>.clearMatch(name: String): AniListTitle? {
    if (plainTitle(name).isEmpty()) return null
    val byTitle = filter { it.hasTitle(name) }
    // Only without an official title, as short synonyms like "Monster" belong to unrelated specials too
    return if (byTitle.isEmpty()) filter { it.hasSynonym(name) }.singleOrNull() else byTitle.singleOrNull()
}

private val SOURCE_TAGS = Regex("""[(\[](dub|dubbed|sub|subbed|tv|uncensored|official|color|colored)[)\]]""")

/** Only the letters and digits, without what sources add to a title. */
internal fun plainTitle(title: String): String {
    return title.lowercase().replace(SOURCE_TAGS, "").filter(Char::isLetterOrDigit)
}

private val USER_QUERY = """
    query(${"$"}id: Int) {
      User(id: ${"$"}id) {
        avatar { large }
        bannerImage
        createdAt
        statistics {
          anime { episodesWatched minutesWatched meanScore statuses { status count } }
          manga { chaptersRead volumesRead meanScore statuses { status count } }
        }
        stats { activityHistory { date amount } }
      }
    }
""".trimIndent()
