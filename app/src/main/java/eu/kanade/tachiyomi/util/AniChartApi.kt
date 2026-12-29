package eu.kanade.tachiyomi.util
import eu.kanade.tachiyomi.animesource.model.SAnime
import eu.kanade.tachiyomi.data.track.anilist.Anilist
import eu.kanade.tachiyomi.data.track.myanimelist.MyAnimeList
import eu.kanade.tachiyomi.network.POST
import eu.kanade.tachiyomi.network.jsonMime
import eu.kanade.tachiyomi.ui.entries.anime.track.AnimeTrackItem
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.domain.entries.anime.model.Anime

class AniChartApi(private val client: OkHttpClient = OkHttpClient()) {

    /** Returns the stored airing data whenever no linked tracker can answer, so callers never overwrite it. */
    internal suspend fun loadAiringTime(
        anime: Anime,
        trackItems: List<AnimeTrackItem>,
        manualFetch: Boolean,
    ): Pair<Int, Long> {
        val stored = Pair(anime.nextEpisodeToAir, anime.nextEpisodeAiringAt)
        if (anime.status == SAnime.COMPLETED.toLong() && !manualFetch) return stored

        val item = trackItems.firstOrNull {
            it.track != null && (it.tracker is Anilist || it.tracker is MyAnimeList)
        } ?: return stored
        val remoteId = item.track!!.remoteId

        return withIOContext {
            when (item.tracker) {
                is Anilist -> getAnilistAiringEpisodeData(remoteId, stored)
                is MyAnimeList -> airingFromMal(remoteId, stored)
                else -> stored
            }
        }
    }

    /** Looks up the AniList airing time of a MAL id, keeping [stored] when the id cannot be resolved. */
    internal suspend fun airingFromMal(idMal: Long, stored: Pair<Int, Long>): Pair<Int, Long> {
        val anilistId = getAlIdFromMal(idMal) ?: return stored
        return getAnilistAiringEpisodeData(anilistId, stored)
    }

    /** Returns null when the lookup fails or the MAL id has no AniList entry. */
    private suspend fun getAlIdFromMal(idMal: Long): Long? {
        return withIOContext {
            val query = """
                query {
                    Media(idMal:$idMal,type: ANIME) {
                        id
                    }
                }
            """.trimMargin()

            val response = try {
                client.newCall(
                    POST(
                        "https://graphql.anilist.co",
                        body = buildJsonObject { put("query", query) }.toString()
                            .toRequestBody(jsonMime),
                    ),
                ).execute()
            } catch (e: Exception) {
                return@withIOContext null
            }
            if (!response.isSuccessful) {
                response.close()
                return@withIOContext null
            }
            return@withIOContext response.body.string().substringAfter("id\":")
                .substringBefore("}")
                .toLongOrNull()?.takeIf { it != 0L }
        }
    }

    /**
     * Returns [stored] when the request fails (rate limit, network, unknown id) so a stored airing
     * time is never wiped by a failed refresh; only a successful answer without a next episode clears it.
     */
    private suspend fun getAnilistAiringEpisodeData(id: Long, stored: Pair<Int, Long>): Pair<Int, Long> {
        return withIOContext {
            val query = """
                query {
                    Media(id:$id) {
                        nextAiringEpisode {
                            episode
                            airingAt
                        }
                    }
                }
            """.trimMargin()
            val response = try {
                client.newCall(
                    POST(
                        "https://graphql.anilist.co",
                        body = buildJsonObject { put("query", query) }.toString()
                            .toRequestBody(jsonMime),
                    ),
                ).execute()
            } catch (e: Exception) {
                return@withIOContext stored
            }
            if (!response.isSuccessful) {
                response.close()
                return@withIOContext stored
            }
            val data = response.body.string()
            val episodeNumber = data.substringAfter("episode\":").substringBefore(",").toIntOrNull() ?: 1
            val airingAt = data.substringAfter("airingAt\":").substringBefore("}").toLongOrNull() ?: 0L

            return@withIOContext Pair(episodeNumber, airingAt)
        }
    }
}
