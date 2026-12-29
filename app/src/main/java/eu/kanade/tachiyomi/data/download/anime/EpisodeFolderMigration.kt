package eu.kanade.tachiyomi.data.download.anime

import android.content.Context
import dev.zacsweers.metro.Inject
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.download.service.DownloadPreferences
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.entries.anime.repository.AnimeRepository
import tachiyomi.domain.items.episode.interactor.GetEpisodesByAnimeId
import tachiyomi.domain.source.anime.service.AnimeSourceManager

/**
 * Moves the episodes that earlier versions downloaded into a folder each out of it, once. One that can't
 * be moved stays where it is, and is still found there.
 */
@Inject
class EpisodeFolderMigration(
    private val context: Context,
    private val provider: AnimeDownloadProvider,
    private val cache: AnimeDownloadCache,
    private val preferences: DownloadPreferences,
    private val animeRepository: AnimeRepository,
    private val getEpisodesByAnimeId: GetEpisodesByAnimeId,
    private val sourceManager: AnimeSourceManager,
) {

    /** @param isQueued tells the episodes that are left alone, as they may be downloading. */
    suspend fun run(isQueued: (Long) -> Boolean) {
        if (preferences.episodesMovedOutOfFolders.get()) return
        cache.awaitIndex()
        val library = animeRepository.getLibraryAnime().map { it.anime }
        val moved = (library + animeRepository.getWatchedAnimeNotInLibrary())
            .distinctBy { it.id }
            .filter { cache.getDownloadCount(it) > 0 }
            .sumOf { moveEpisodes(it, isQueued) }
        preferences.episodesMovedOutOfFolders.set(true)
        if (moved > 0) {
            logcat(LogPriority.INFO) { "Moved $moved downloaded episodes into the folder of their anime" }
            cache.invalidateCache()
        }
    }

    private suspend fun moveEpisodes(anime: Anime, isQueued: (Long) -> Boolean): Int {
        val source = sourceManager.getOrStub(anime.source)
        val animeDir = provider.findAnimeDir(anime.title, source) ?: return 0
        val episodes = getEpisodesByAnimeId.await(anime.id)
        return episodes.filterNot { isQueued(it.id) }.count { episode ->
            val folder = provider.findEpisodes(listOf(episode), anime, source).second
                .singleOrNull()?.entries?.singleOrNull()?.takeIf { it.isDirectory }
                ?: return@count false
            val name = provider.getEpisodeFileName(episode, episodes)
            moveIntoAnimeDir(context, folder, animeDir, name, replaces = false, mayCopy = false) != null
        }
    }
}
