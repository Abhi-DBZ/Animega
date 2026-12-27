package eu.kanade.tachiyomi.data.anilist

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.domain.entries.anime.interactor.SetAnimeViewerFlags
import eu.kanade.domain.entries.anime.interactor.UpdateAnime
import eu.kanade.tachiyomi.animesource.model.SAnime
import eu.kanade.tachiyomi.data.home.AniListMedia
import eu.kanade.tachiyomi.data.track.TrackerManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import logcat.LogPriority
import tachiyomi.core.common.preference.Preference
import tachiyomi.core.common.preference.PreferenceStore
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.entries.anime.interactor.GetAnime
import tachiyomi.domain.entries.anime.interactor.GetLibraryAnime
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.library.service.LibraryPreferences
import tachiyomi.domain.track.anime.interactor.GetAnimeTracks
import kotlin.time.Duration.Companion.hours

/**
 * Keeps the time the next episode airs of everything ongoing in the library, so the calendar isn't left to guess.
 * Linked anime are asked for by their link, all others by their title.
 */
@Inject
@SingleIn(AppScope::class)
class AiringTimes(
    private val lookup: AniListLookup,
    private val getLibraryAnime: GetLibraryAnime,
    private val getAnime: GetAnime,
    private val getAnimeTracks: GetAnimeTracks,
    private val setAnimeViewerFlags: SetAnimeViewerFlags,
    private val updateAnime: UpdateAnime,
    private val libraryPreferences: LibraryPreferences,
    preferenceStore: PreferenceStore,
) {

    private val mutex = Mutex()
    private val checkedAt = preferenceStore.getLong(Preference.appStateKey("anilist_airing_checked_at"), 0)

    /** Does nothing if the last check isn't long ago. */
    suspend fun update() {
        if (!libraryPreferences.useTrackerAiringTime.get()) return
        if (System.currentTimeMillis() - checkedAt.get() < CHECK_INTERVAL.inWholeMilliseconds) return
        if (!mutex.tryLock()) return
        try {
            check()
            checkedAt.set(System.currentTimeMillis())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logcat(LogPriority.WARN, e) { "Failed to look up airing times" }
        } finally {
            mutex.unlock()
        }
    }

    private suspend fun check() {
        val ongoing = getLibraryAnime.await()
            .map { it.anime }
            .distinctBy { it.id }
            .filter { it.status == SAnime.ONGOING.toLong() || it.status == SAnime.UPCOMING.toLong() }
        val aniListIds = getAnimeTracks.await()
            .filter { it.trackerId == TrackerManager.ANILIST }
            .associate { it.animeId to it.remoteId }
        val (linked, others) = ongoing.partition { it.id in aniListIds }
        val now = System.currentTimeMillis() / 1000

        linked.chunked(AniListLookup.MAX_IDS).forEach { chunk ->
            val next = lookup.nextEpisodes(chunk.map { aniListIds.getValue(it.id) }.distinct())
            chunk.forEach { anime -> next[aniListIds.getValue(anime.id)]?.let { store(anime, it) } }
        }
        // This takes minutes in a big library, so those without a known time come first
        others.sortedBy { it.nextEpisodeAiringAt > now }.chunked(AniListLookup.MAX_TITLES).forEach { chunk ->
            val results = lookup.search(chunk.map { it.title }, isAnime = true, airingOnly = true)
            chunk.zip(results).forEach { (anime, found) ->
                found.clearMatch(anime.title)?.nextAiringEpisode?.let { store(anime, it) }
            }
        }
    }

    private suspend fun store(anime: Anime, next: AniListMedia.AiringEpisode) {
        if (next.episode == anime.nextEpisodeToAir && next.airingAt == anime.nextEpisodeAiringAt) return
        setAnimeViewerFlags.awaitSetNextEpisodeAiring(anime.id, Pair(next.episode, next.airingAt))
        // The calendar goes by the next update. One set by hand stays as it is.
        val stored = getAnime.await(anime.id) ?: return
        if (stored.fetchInterval >= 0) updateAnime.awaitUpdateFetchInterval(stored)
    }
}

private val CHECK_INTERVAL = 12.hours
