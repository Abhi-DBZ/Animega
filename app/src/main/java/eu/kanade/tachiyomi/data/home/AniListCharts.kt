package eu.kanade.tachiyomi.data.home

import android.content.Context
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.data.anilist.AniListRequests
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import logcat.LogPriority
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.core.common.util.system.logcat
import java.io.File
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds

/**
 * What's trending and coming soon on AniList, which needs no account. The last answer is kept, so Home isn't empty
 * without a connection and doesn't ask again on every visit.
 */
@Inject
@SingleIn(AppScope::class)
class AniListCharts(
    context: Context,
    private val requests: AniListRequests,
    private val json: Json,
) {

    private val cacheFile = File(context.cacheDir, "anilist_charts.json")

    /** Returns null if there is neither a connection nor an earlier answer. */
    suspend fun get(forceRefresh: Boolean = false): AniListChartsData? = withIOContext {
        val isRecent = System.currentTimeMillis() - cacheFile.lastModified() < CACHE_DURATION.inWholeMilliseconds
        if (isRecent && !forceRefresh) readCache()?.let { return@withIOContext it }
        val known = readCache()
        try {
            // When AniList is busy, the earlier answer is better than a long wait
            if (known == null) fetch() else withTimeoutOrNull(MAX_WAIT) { fetch() } ?: known
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logcat(LogPriority.WARN, e) { "Failed to load the AniList charts" }
            known
        }
    }

    private suspend fun fetch(): AniListChartsData {
        val answer = requests.post(QUERY, cost = 3)
        val charts = parseAniListCharts(json, answer)
        cacheFile.writeText(answer)
        return charts
    }

    private fun readCache(): AniListChartsData? {
        return runCatching { parseAniListCharts(json, cacheFile.readText()) }.getOrNull()
    }
}

internal fun parseAniListCharts(json: Json, answer: String): AniListChartsData {
    return json.decodeFromString<AniListAnswer>(answer).data
}

@Serializable
private data class AniListAnswer(val data: AniListChartsData)

@Serializable
data class AniListChartsData(
    @SerialName("trendingAnime") private val trendingAnimePage: AniListPage,
    @SerialName("upcomingAnime") private val upcomingAnimePage: AniListPage,
    @SerialName("trendingManga") private val trendingMangaPage: AniListPage,
) {
    val trendingAnime: List<AniListMedia> get() = trendingAnimePage.media
    val upcomingAnime: List<AniListMedia> get() = upcomingAnimePage.media
    val trendingManga: List<AniListMedia> get() = trendingMangaPage.media
}

@Serializable
data class AniListPage(val media: List<AniListMedia>)

@Serializable
data class AniListMedia(
    val id: Long,
    @SerialName("title") private val titles: Titles,
    @SerialName("coverImage") private val cover: Cover? = null,
    val bannerImage: String? = null,
    val startDate: StartDate? = null,
    val nextAiringEpisode: AiringEpisode? = null,
    val format: String? = null,
    val averageScore: Int? = null,
    val type: String? = null,
    val isAdult: Boolean? = null,
) {
    val title: String get() = titles.english ?: titles.romaji.orEmpty()

    /** Every name it's known under, to find it in the library. */
    val allTitles: List<String> get() = listOfNotNull(titles.english, titles.romaji)

    val coverUrl: String? get() = cover?.extraLarge

    @Serializable
    data class Titles(val romaji: String? = null, val english: String? = null)

    @Serializable
    data class Cover(val extraLarge: String? = null)

    @Serializable
    data class StartDate(val year: Int? = null, val month: Int? = null, val day: Int? = null)

    /** @property airingAt in seconds since 1970. */
    @Serializable
    data class AiringEpisode(val episode: Int, val airingAt: Long)
}

private val CACHE_DURATION = 6.hours
private val MAX_WAIT = 10.seconds

private val QUERY = """
    query {
      trendingAnime: Page(perPage: 12) {
        media(type: ANIME, sort: TRENDING_DESC, isAdult: false) { ...Item }
      }
      upcomingAnime: Page(perPage: 20) {
        media(type: ANIME, status: NOT_YET_RELEASED, sort: POPULARITY_DESC, isAdult: false) { ...Item }
      }
      trendingManga: Page(perPage: 20) {
        media(type: MANGA, format_not: NOVEL, sort: TRENDING_DESC, isAdult: false) { ...Item }
      }
    }
    fragment Item on Media {
      id
      title { romaji english }
      coverImage { extraLarge }
      bannerImage
      startDate { year month }
      nextAiringEpisode { episode airingAt }
    }
""".trimIndent()
