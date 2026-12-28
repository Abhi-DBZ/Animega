package eu.kanade.tachiyomi.ui.home

import dev.zacsweers.metro.Inject
import eu.kanade.domain.history.ChapterPageCounts
import eu.kanade.domain.history.HistoryEntry
import eu.kanade.domain.history.HistoryMedia
import eu.kanade.domain.history.HistoryProgress
import eu.kanade.domain.history.toHistoryEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import tachiyomi.domain.history.anime.interactor.GetAnimeHistory
import tachiyomi.domain.history.anime.interactor.GetNextEpisodes
import tachiyomi.domain.history.manga.interactor.GetMangaHistory
import tachiyomi.domain.history.manga.interactor.GetNextChapters
import tachiyomi.domain.updates.anime.interactor.GetAnimeUpdates
import tachiyomi.domain.updates.manga.interactor.GetMangaUpdates
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days

/** An anime or manga with the episode or chapter to go on with. */
data class ContinueEntry(val media: HistoryMedia, val entry: HistoryEntry)

private const val CONTINUE_LIMIT = 6

/** Titles looked at to fill the rows to continue with, as those without anything left are skipped. */
private const val CONTINUE_CANDIDATES = 15

/** What was watched and read last, newest first. Secret titles and those without anything left aren't in it. */
@Inject
class GetContinueEntries(
    private val getAnimeHistory: GetAnimeHistory,
    private val getMangaHistory: GetMangaHistory,
    private val getAnimeUpdates: GetAnimeUpdates,
    private val getMangaUpdates: GetMangaUpdates,
    private val getNextEpisodes: GetNextEpisodes,
    private val getNextChapters: GetNextChapters,
    private val secretEntries: SecretEntries,
    private val chapterPageCounts: ChapterPageCounts,
) {

    fun subscribe(): Flow<List<ContinueEntry>> {
        val newSince = (Clock.System.now() - 30.days).toEpochMilliseconds()
        // The updates are only a trigger here: a finished title can be continued again once it gets something new
        val anime = combine(
            getAnimeHistory.subscribeEntries("").distinctUntilChanged(),
            secretEntries.anime,
            getAnimeUpdates.subscribe(seen = false, after = newSince).distinctUntilChanged(),
        ) { history, secret, _ ->
            history.filterNot { it.animeId in secret }
                .map { it.toHistoryEntry(sourceName = "") }
                .toContinueRows(::nextEpisode)
        }
        val manga = combine(
            getMangaHistory.subscribeEntries("").distinctUntilChanged(),
            secretEntries.manga,
            getMangaUpdates.subscribe(read = false, after = newSince).distinctUntilChanged(),
        ) { history, secret, _ ->
            history.filterNot { it.mangaId in secret }
                .map { it.toHistoryEntry(sourceName = "") }
                .toContinueRows(::nextChapter)
        }
            .combine(chapterPageCounts.changes()) { rows, pageCounts -> rows.map { it.withPageCount(pageCounts) } }
        return combine(anime, manga) { animeRows, mangaRows ->
            val entries = animeRows.map { ContinueEntry(HistoryMedia.Anime, it) } +
                mangaRows.map { ContinueEntry(HistoryMedia.Manga, it) }
            entries.sortedByDescending { it.entry.viewedAt }
        }
    }

    /** The titles used last, each with the item to go on with: the unfinished one, or else the one after it. */
    private suspend fun List<HistoryEntry>.toContinueRows(
        next: suspend (HistoryEntry) -> HistoryEntry?,
    ): List<HistoryEntry> {
        val rows = mutableListOf<HistoryEntry>()
        for (entry in distinctBy { it.titleId }.take(CONTINUE_CANDIDATES)) {
            val row = if (entry.isSeen) next(entry) else entry
            if (row != null) rows += row
            if (rows.size == CONTINUE_LIMIT) break
        }
        return rows
    }

    private suspend fun nextEpisode(entry: HistoryEntry): HistoryEntry? {
        val episode = getNextEpisodes.await(entry.titleId, entry.itemId, onlyUnseen = false)
            .firstOrNull { !it.seen }
            ?: return null
        return entry.copy(
            itemId = episode.id,
            number = episode.episodeNumber,
            itemName = episode.name,
            isSeen = false,
            progress = HistoryProgress(episode.lastSecondSeen, episode.totalSeconds)
                .takeIf { episode.lastSecondSeen > 0 },
        )
    }

    private suspend fun nextChapter(entry: HistoryEntry): HistoryEntry? {
        val chapter = getNextChapters.await(entry.titleId, entry.itemId, onlyUnread = false)
            .firstOrNull { !it.read }
            ?: return null
        return entry.copy(
            itemId = chapter.id,
            number = chapter.chapterNumber,
            itemName = chapter.name,
            isSeen = false,
            progress = HistoryProgress(chapter.lastPageRead, total = 0).takeIf { chapter.lastPageRead > 0 },
        )
    }

    /** The database doesn't know how many pages a chapter has, only the reader does. */
    private fun HistoryEntry.withPageCount(pageCounts: Map<Long, Int>): HistoryEntry {
        val count = pageCounts[itemId] ?: return this
        return copy(progress = progress?.copy(total = count.toLong()))
    }
}
