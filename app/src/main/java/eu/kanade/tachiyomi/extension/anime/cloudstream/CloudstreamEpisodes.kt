package eu.kanade.tachiyomi.extension.anime.cloudstream

import com.lagradost.cloudstream3.AnimeLoadResponse
import com.lagradost.cloudstream3.DubStatus
import com.lagradost.cloudstream3.Episode
import com.lagradost.cloudstream3.LiveStreamLoadResponse
import com.lagradost.cloudstream3.LoadResponse
import com.lagradost.cloudstream3.MovieLoadResponse
import com.lagradost.cloudstream3.TorrentLoadResponse
import com.lagradost.cloudstream3.TvSeriesLoadResponse
import eu.kanade.tachiyomi.animesource.model.SEpisode
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/**
 * The episodes of a Cloudstream page as the app keeps them.
 *
 * What an extension needs to find the videos can be different each time the page is loaded, so it isn't
 * the address of the episode: watched episodes would come back as new ones. It's kept in the memo instead,
 * and the address says which episode of the page it is.
 */
internal object CloudstreamEpisodes {

    private const val SEPARATOR = "#episode="
    private const val DATA = "cloudstream.data"
    private const val TORRENT = "cloudstream.torrent"

    fun pageUrl(episodeUrl: String): String = episodeUrl.substringBeforeLast(SEPARATOR)

    fun data(episode: SEpisode): String? = episode.memoText(DATA)

    fun torrent(episode: SEpisode): String? = episode.memoText(TORRENT)

    /** Newest first, as the app expects them. */
    fun of(pageUrl: String, page: LoadResponse): List<SEpisode> = when (page) {
        is MovieLoadResponse -> listOfNotNull(single(pageUrl, "Movie", DATA, page.dataUrl))
        is LiveStreamLoadResponse -> listOfNotNull(single(pageUrl, "Live", DATA, page.dataUrl))
        is TorrentLoadResponse -> listOfNotNull(single(pageUrl, "Movie", TORRENT, page.magnet ?: page.torrent))
        is TvSeriesLoadResponse -> series(pageUrl, mapOf(DubStatus.None to page.episodes))
        is AnimeLoadResponse -> series(pageUrl, page.episodes)
        else -> emptyList()
    }

    private fun single(pageUrl: String, name: String, key: String, value: String?): SEpisode? {
        if (value.isNullOrBlank()) return null
        return SEpisode.create().apply {
            url = pageUrl + SEPARATOR + "1"
            this.name = name
            episode_number = 1f
            memo = JsonObject(mapOf(key to JsonPrimitive(value)))
        }
    }

    private fun series(pageUrl: String, versions: Map<DubStatus, List<Episode>>): List<SEpisode> {
        val usedKeys = mutableSetOf<String>()
        val hasVersions = versions.count { it.value.isNotEmpty() } > 1
        return versions.flatMap { (version, episodes) ->
            number(episodes).map { (episode, number) ->
                val key = listOfNotNull(
                    episode.season?.let { "s$it" },
                    "e${episode.episode ?: "-${episodes.indexOf(episode) + 1}"}",
                    version.name.lowercase().takeIf { version != DubStatus.None },
                ).joinToString("")
                val uniqueKey = generateSequence(1) { it + 1 }
                    .map { if (it == 1) key else "$key-$it" }
                    .first(usedKeys::add)
                SEpisode.create().apply {
                    url = pageUrl + SEPARATOR + uniqueKey
                    name = nameOf(episode, number, hasSeasons(episodes))
                    episode_number = number.toFloat()
                    scanlator = when {
                        !hasVersions -> null
                        version == DubStatus.Dubbed -> "Dub"
                        version == DubStatus.Subbed -> "Sub"
                        else -> null
                    }
                    date_upload = episode.date ?: 0L
                    summary = episode.description
                    preview_url = episode.posterUrl
                    memo = JsonObject(mapOf(DATA to JsonPrimitive(episode.data)))
                }
            }
        }
            .sortedByDescending { it.episode_number }
    }

    /** With several seasons they're counted through, as every season starts at 1 again. */
    private fun number(episodes: List<Episode>): List<Pair<Episode, Int>> {
        val numbers = episodes.map { it.episode }
        if (!hasSeasons(episodes) && null !in numbers && numbers.distinct().size == numbers.size) {
            return episodes.map { it to it.episode!! }
        }
        return episodes
            // Specials, which are season 0, at the end
            .sortedWith(
                compareBy(
                    { it.season?.takeIf { season -> season > 0 } ?: Int.MAX_VALUE },
                    { it.episode ?: Int.MAX_VALUE },
                ),
            )
            .mapIndexed { index, episode -> episode to index + 1 }
    }

    private fun hasSeasons(episodes: List<Episode>): Boolean = episodes.distinctBy { it.season }.size > 1

    private fun nameOf(episode: Episode, number: Int, hasSeasons: Boolean): String {
        val season = episode.season
        val place = when {
            hasSeasons && season == 0 -> "Special ${episode.episode ?: number}"
            hasSeasons && season != null -> "S$season E${episode.episode ?: number}"
            else -> "Episode ${episode.episode ?: number}"
        }
        val title = episode.name?.trim().orEmpty()
        return when {
            title.isEmpty() || title.equals(place, ignoreCase = true) -> place
            !hasSeasons && title.startsWith("Episode", ignoreCase = true) -> title
            else -> "$place - $title"
        }
    }

    private fun SEpisode.memoText(key: String): String? = (memo[key] as? JsonPrimitive)?.contentOrNull
}
