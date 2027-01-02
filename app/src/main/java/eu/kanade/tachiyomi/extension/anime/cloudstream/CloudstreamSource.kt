package eu.kanade.tachiyomi.extension.anime.cloudstream

import android.content.Context
import androidx.preference.Preference
import androidx.preference.PreferenceScreen
import com.lagradost.cloudstream3.CommonActivity
import com.lagradost.cloudstream3.EpisodeResponse
import com.lagradost.cloudstream3.LoadResponse
import com.lagradost.cloudstream3.MainAPI
import com.lagradost.cloudstream3.MainPageRequest
import com.lagradost.cloudstream3.MovieLoadResponse
import com.lagradost.cloudstream3.SearchResponse
import com.lagradost.cloudstream3.ShowStatus
import com.lagradost.cloudstream3.SubtitleFile
import com.lagradost.cloudstream3.USER_AGENT
import com.lagradost.cloudstream3.utils.DrmExtractorLink
import com.lagradost.cloudstream3.utils.ExtractorLink
import com.lagradost.cloudstream3.utils.Qualities
import eu.kanade.tachiyomi.animesource.ConfigurableAnimeSource
import eu.kanade.tachiyomi.animesource.model.AnimeFilter
import eu.kanade.tachiyomi.animesource.model.AnimeFilterList
import eu.kanade.tachiyomi.animesource.model.AnimesPage
import eu.kanade.tachiyomi.animesource.model.Credit
import eu.kanade.tachiyomi.animesource.model.Hoster
import eu.kanade.tachiyomi.animesource.model.SAnime
import eu.kanade.tachiyomi.animesource.model.SAnimeEpisodeUpdate
import eu.kanade.tachiyomi.animesource.model.SEpisode
import eu.kanade.tachiyomi.animesource.model.Track
import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.animesource.online.AnimeHttpSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import logcat.LogPriority
import okhttp3.Headers
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.core.common.util.system.logcat
import tachiyomi.i18n.MR
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.ConcurrentLinkedQueue

/** A site of a Cloudstream extension, as a source like any other. */
internal open class CloudstreamSource(
    private val api: MainAPI,
    pluginName: String,
    override val lang: String,
) : AnimeHttpSource() {

    override val name: String = api.name

    override val baseUrl: String get() = api.mainUrl

    // Of what stays the same when an update gives the site another address or language
    override val id: Long = idOf("cloudstream/$pluginName/${api.name}")

    override val supportsLatest: Boolean = false

    /** The page opened last, which is asked for its related titles right after. */
    @Volatile
    private var lastPage: Pair<String, LoadResponse>? = null

    override suspend fun getPopularAnime(page: Int): AnimesPage = getCategory(page, 0)

    override suspend fun getLatestUpdates(page: Int): AnimesPage = getCategory(page, 0)

    override suspend fun getSearchAnime(page: Int, query: String, filters: AnimeFilterList): AnimesPage {
        if (query.isBlank()) {
            return getCategory(page, filters.filterIsInstance<CategoryFilter>().firstOrNull()?.state ?: 0)
        }
        val results = call { api.search(query, page) }
        return AnimesPage(results?.items.orEmpty().toAnimes(), results?.hasNext == true)
    }

    override fun getFilterList(): AnimeFilterList {
        val names = if (api.hasMainPage) api.mainPage.map { it.name } else emptyList()
        return if (names.size > 1) AnimeFilterList(CategoryFilter(names.toTypedArray())) else AnimeFilterList()
    }

    private suspend fun getCategory(page: Int, index: Int): AnimesPage {
        // Some are only for searching
        val categories = if (api.hasMainPage) api.mainPage else emptyList()
        val category = categories.getOrNull(index) ?: return AnimesPage(emptyList(), false)
        val response = call {
            api.getMainPage(page, MainPageRequest(category.name, category.data, category.horizontalImages))
        }
        val isWholePage = category.name.isEmpty() && category.data.isEmpty()
        return AnimesPage(
            animes = response?.items.orEmpty().flatMap { it.list }.toAnimes(),
            hasNextPage = response?.hasNext == true && !isWholePage,
        )
    }

    private fun List<SearchResponse>.toAnimes(): List<SAnime> = distinctBy { it.url }.map { result ->
        SAnime.create().apply {
            url = result.url
            title = result.name
            thumbnail_url = result.posterUrl
        }
    }

    override suspend fun getAnimeEpisodeUpdate(
        anime: SAnime,
        episodes: List<SEpisode>,
        fetchDetails: Boolean,
        fetchEpisodes: Boolean,
    ): SAnimeEpisodeUpdate {
        if (!fetchDetails && !fetchEpisodes) return SAnimeEpisodeUpdate(anime, episodes)
        // Both are on the same page
        val page = load(anime.url)
        return SAnimeEpisodeUpdate(
            anime = if (fetchDetails) page.toDetails(anime) else anime,
            episodes = if (fetchEpisodes) CloudstreamEpisodes.of(anime.url, page) else episodes,
        )
    }

    override suspend fun getAnimeDetails(anime: SAnime): SAnime = load(anime.url).toDetails(anime)

    override suspend fun getEpisodeList(anime: SAnime): List<SEpisode> =
        CloudstreamEpisodes.of(anime.url, load(anime.url))

    override suspend fun getSeasonList(anime: SAnime): List<SAnime> = emptyList()

    override suspend fun fetchRelatedAnimeList(anime: SAnime): List<SAnime> {
        val page = lastPage?.takeIf { it.first == anime.url }?.second ?: load(anime.url)
        return page.recommendations.orEmpty().toAnimes()
    }

    private suspend fun load(url: String): LoadResponse {
        val page = call { api.load(url) } ?: throw IOException("$name has nothing at this address")
        lastPage = url to page
        return page
    }

    private fun LoadResponse.toDetails(anime: SAnime): SAnime = anime.copy().also { details ->
        details.title = name.ifBlank { anime.title }
        details.thumbnail_url = posterUrl ?: anime.thumbnail_url
        details.background_url = backgroundPosterUrl ?: anime.background_url
        details.genre = (listOfNotNull(year?.toString()) + tags.orEmpty()).joinToString().ifEmpty { null }
        details.description = plot
        details.cast = actors?.map { Credit(it.actor.name, it.roleString, image_url = it.actor.image) }
        details.status = when {
            this is MovieLoadResponse -> SAnime.COMPLETED
            this !is EpisodeResponse -> SAnime.UNKNOWN
            showStatus == ShowStatus.Completed -> SAnime.COMPLETED
            showStatus == ShowStatus.Ongoing -> SAnime.ONGOING
            else -> SAnime.UNKNOWN
        }
        details.initialized = true
    }

    override fun getAnimeUrl(anime: SAnime): String = webUrl(anime.url)

    override fun getEpisodeUrl(episode: SEpisode): String = webUrl(CloudstreamEpisodes.pageUrl(episode.url))

    // Some put everything they need into the address, which then isn't one
    private fun webUrl(url: String): String = url.takeIf { it.startsWith("http") } ?: baseUrl

    override suspend fun getHosterList(episode: SEpisode): List<Hoster> {
        CloudstreamEpisodes.torrent(episode)?.let {
            return listOf(Hoster(hosterName = "Torrent", videoList = listOf(Video(videoUrl = it, videoTitle = name))))
        }
        val data = CloudstreamEpisodes.data(episode)
        val first = data?.let { runCatchingCancellable { loadHosters(it) } }
        first?.getOrNull()?.takeIf { it.isNotEmpty() }?.let { return it }

        // Restored from a backup, or what was kept is too old by now
        val fresh = CloudstreamEpisodes.pageUrl(episode.url)
            .let { CloudstreamEpisodes.of(it, load(it)) }
            .firstOrNull { it.url == episode.url }
            ?.let(CloudstreamEpisodes::data)
        return if (fresh != null && fresh != data) loadHosters(fresh) else first?.getOrThrow().orEmpty()
    }

    private suspend fun loadHosters(data: String): List<Hoster> {
        // Extensions look at several servers at once
        val links = ConcurrentLinkedQueue<ExtractorLink>()
        val subtitles = ConcurrentLinkedQueue<SubtitleFile>()
        val timeout = (api.loadLinksTimeoutMs ?: LINKS_TIMEOUT_MILLIS).coerceIn(1_000L, MAX_LINKS_TIMEOUT_MILLIS)
        try {
            withTimeoutOrNull(timeout) {
                call { api.loadLinks(data, false, { subtitles.add(it) }, { links.add(it) }) }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // One server failing doesn't matter if others were found
            if (links.isEmpty()) throw e
            logcat(LogPriority.WARN, e) { "$name: not all servers could be read" }
        }
        return CloudstreamVideos.hosters(links.toList(), subtitles.toList())
    }

    /**
     * Calls the extension. Whatever goes wrong in there is its own fault, and must not stop the app: the
     * ones built for another version of Cloudstream throw errors, not exceptions.
     */
    private suspend fun <T> call(block: suspend () -> T): T = withContext(Dispatchers.IO) {
        try {
            block()
        } catch (e: TimeoutCancellationException) {
            throw IOException("$name took too long", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: NotImplementedError) {
            throw UnsupportedOperationException("$name doesn't support this", e)
        } catch (e: LinkageError) {
            throw IOException("$name needs something this app doesn't have: ${e.message}", e)
        } catch (e: StackOverflowError) {
            throw IOException("$name failed", e)
        }
    }

    private suspend fun <T> runCatchingCancellable(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    private class CategoryFilter(names: Array<String>) : AnimeFilter.Select<String>("Category", names)

    private companion object {
        const val LINKS_TIMEOUT_MILLIS = 60_000L
        const val MAX_LINKS_TIMEOUT_MILLIS = 180_000L

        fun idOf(key: String): Long = MessageDigest.getInstance("MD5").digest(key.lowercase().toByteArray())
            .take(Long.SIZE_BYTES)
            .fold(0L) { id, byte -> (id shl Byte.SIZE_BITS) or (byte.toLong() and 0xff) } and Long.MAX_VALUE
    }
}

/** One whose extension brings its own settings page. */
internal class ConfigurableCloudstreamSource(
    api: MainAPI,
    pluginName: String,
    lang: String,
    private val openSettings: (Context) -> Unit,
) : CloudstreamSource(api, pluginName, lang), ConfigurableAnimeSource {

    override fun setupPreferenceScreen(screen: PreferenceScreen) {
        val settings = Preference(screen.context).apply {
            title = context.stringResource(MR.strings.action_settings)
            isIconSpaceReserved = false
            setOnPreferenceClickListener {
                try {
                    openSettings(CommonActivity.activity ?: context)
                } catch (e: Throwable) {
                    logcat(LogPriority.ERROR, e) { "$name: couldn't open the settings" }
                    CommonActivity.showToast(e.message ?: e.toString())
                }
                true
            }
        }
        screen.addPreference(settings)
    }
}

/** The servers of an episode out of the links an extension found. */
internal object CloudstreamVideos {

    fun hosters(links: List<ExtractorLink>, subtitles: List<SubtitleFile>): List<Hoster> {
        val tracks = subtitles.distinctBy { it.url }.map { Track(it.url, it.lang) }
        return links
            // The player can't open protected ones
            .filter { it !is DrmExtractorLink && it.url.isNotBlank() }
            .distinctBy { it.url }
            .groupBy { it.source }
            .map { (source, variants) ->
                Hoster(
                    hosterName = source,
                    videoList = variants.sortedByDescending { it.height ?: 0 }.map { it.toVideo(tracks) },
                )
            }
    }

    private val ExtractorLink.height: Int?
        get() = quality.takeIf { it > 0 && it != Qualities.Unknown.value }

    private fun ExtractorLink.toVideo(subtitles: List<Track>): Video {
        val height = height
        val title = name.trim().ifEmpty { source }
        return Video(
            videoUrl = url,
            videoTitle = if (height == null || "$height" in title) title else "$title ${height}p",
            resolution = height,
            headers = headers(),
            subtitleTracks = subtitles,
            audioTracks = audioTracks.mapIndexed { index, audio -> Track(audio.url, "Audio ${index + 1}") },
            initialized = true,
        )
    }

    private fun ExtractorLink.headers(): Headers {
        val builder = Headers.Builder()
        getAllHeaders().forEach { (name, value) ->
            // Some have line breaks or other characters a header can't have
            runCatching { builder[name.trim()] = value.trim() }
        }
        if (builder["User-Agent"] == null) builder["User-Agent"] = USER_AGENT
        return builder.build()
    }
}
