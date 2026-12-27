package eu.kanade.tachiyomi.ui.home

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import eu.kanade.domain.history.ChapterPageCounts
import eu.kanade.domain.history.HistoryEntry
import eu.kanade.domain.history.HistoryMedia
import eu.kanade.domain.history.HistoryProgress
import eu.kanade.domain.history.toHistoryEntry
import eu.kanade.tachiyomi.data.anilist.AiringTimes
import eu.kanade.tachiyomi.data.anilist.FindInLibrary
import eu.kanade.tachiyomi.data.home.AniListCharts
import eu.kanade.tachiyomi.data.home.AniListChartsData
import eu.kanade.tachiyomi.data.home.AniListMedia
import eu.kanade.tachiyomi.data.library.anime.AnimeLibraryUpdateJob
import eu.kanade.tachiyomi.data.library.manga.MangaLibraryUpdateJob
import eu.kanade.tachiyomi.ui.library.SecretCategoryFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.WhileSubscribed
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn
import mihon.domain.calendar.DAYS_PER_WEEK
import mihon.domain.upcoming.anime.interactor.GetUpcomingAnime
import mihon.domain.upcoming.anime.model.UpcomingAnime
import tachiyomi.core.common.util.lang.launchIO
import tachiyomi.domain.category.anime.interactor.GetAnimeCategories
import tachiyomi.domain.category.manga.interactor.GetMangaCategories
import tachiyomi.domain.category.model.Category
import tachiyomi.domain.entries.anime.interactor.GetLibraryAnime
import tachiyomi.domain.entries.manga.interactor.GetLibraryManga
import tachiyomi.domain.history.anime.interactor.GetAnimeHistory
import tachiyomi.domain.history.anime.interactor.GetNextEpisodes
import tachiyomi.domain.history.manga.interactor.GetMangaHistory
import tachiyomi.domain.history.manga.interactor.GetNextChapters
import tachiyomi.domain.upcoming.service.UpcomingPreferences
import tachiyomi.domain.updates.anime.interactor.GetAnimeUpdates
import tachiyomi.domain.updates.manga.interactor.GetMangaUpdates
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds

private const val CONTINUE_LIMIT = 6
private const val NEW_LIMIT = 20

/** Titles looked at to fill the rows to continue with, as those without anything left are skipped. */
private const val CONTINUE_CANDIDATES = 15

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class HomeFeedScreenModel(
    private val context: Context,
    getAnimeHistory: GetAnimeHistory,
    getMangaHistory: GetMangaHistory,
    getAnimeUpdates: GetAnimeUpdates,
    getMangaUpdates: GetMangaUpdates,
    getAnimeCategories: GetAnimeCategories,
    getMangaCategories: GetMangaCategories,
    getLibraryAnime: GetLibraryAnime,
    getLibraryManga: GetLibraryManga,
    private val findInLibrary: FindInLibrary,
    private val getNextEpisodes: GetNextEpisodes,
    private val getNextChapters: GetNextChapters,
    private val aniListCharts: AniListCharts,
    private val airingTimes: AiringTimes,
    chapterPageCounts: ChapterPageCounts,
    private val getUpcomingAnime: GetUpcomingAnime,
    upcomingPreferences: UpcomingPreferences,
) : ViewModel() {

    private val secretAnime = combine(getAnimeCategories.subscribe(), getLibraryAnime.subscribe()) { categories, rows ->
        secretIds(categories, rows, entryId = { it.id }, categoryId = { it.category })
    }
        .distinctUntilChanged()

    private val secretManga = combine(getMangaCategories.subscribe(), getLibraryManga.subscribe()) { categories, rows ->
        secretIds(categories, rows, entryId = { it.id }, categoryId = { it.category })
    }
        .distinctUntilChanged()

    private val newSince = (Clock.System.now() - 30.days).toEpochMilliseconds()
    private val animeUpdates = getAnimeUpdates.subscribe(seen = false, after = newSince).distinctUntilChanged()
    private val mangaUpdates = getMangaUpdates.subscribe(read = false, after = newSince).distinctUntilChanged()

    // The updates are only a trigger here: a finished title can be continued again once it gets something new
    private val continueAnime: Flow<List<HistoryEntry>> = combine(
        getAnimeHistory.subscribeEntries("").distinctUntilChanged(),
        secretAnime,
        animeUpdates,
    ) { history, secret, _ ->
        history.filterNot { it.animeId in secret }
            .map { it.toHistoryEntry(sourceName = "") }
            .toContinueRows(::nextEpisode)
    }

    private val continueManga: Flow<List<HistoryEntry>> = combine(
        getMangaHistory.subscribeEntries("").distinctUntilChanged(),
        secretManga,
        mangaUpdates,
    ) { history, secret, _ ->
        history.filterNot { it.mangaId in secret }
            .map { it.toHistoryEntry(sourceName = "") }
            .toContinueRows(::nextChapter)
    }
        .combine(chapterPageCounts.changes()) { rows, pageCounts -> rows.map { it.withPageCount(pageCounts) } }

    private val newEpisodes: Flow<List<NewEntry>> = combine(animeUpdates, secretAnime) { updates, secret ->
        updates.filterNot { it.animeId in secret }
            .sortedByDescending { it.dateFetch }
            .groupBy { it.animeId }
            .map { (id, items) ->
                val latest = items.first()
                NewEntry(id, latest.animeTitle, latest.episodeName, latest.coverData, items.size)
            }
            .take(NEW_LIMIT)
    }

    private val newChapters: Flow<List<NewEntry>> = combine(mangaUpdates, secretManga) { updates, secret ->
        updates.filterNot { it.mangaId in secret }
            .sortedByDescending { it.dateFetch }
            .groupBy { it.mangaId }
            .map { (id, items) ->
                val latest = items.first()
                NewEntry(id, latest.mangaTitle, latest.chapterName, latest.coverData, items.size)
            }
            .take(NEW_LIMIT)
    }

    /** What airs in the days Home shows, for the categories chosen on the calendar page. */
    private val upcomingEpisodes: Flow<List<UpcomingAnime>> = combine(
        upcomingPreferences.animeFilterExcludedCategories.changes(),
        upcomingPreferences.animeFilterIncludedCategories.changes(),
    ) { excluded, included -> excluded to included }
        .flatMapLatest { (excluded, included) ->
            getUpcomingAnime.subscribe(excludedCategories = excluded, includedCategories = included)
        }
        .combine(secretAnime) { upcoming, secret ->
            val end = Clock.System.todayIn(TimeZone.currentSystemDefault()).plus(DAYS_PER_WEEK, DateTimeUnit.DAY)
            upcoming.filter { it.anime.id !in secret && it.releaseDate < end }
        }
        .distinctUntilChanged()
        // The rest of Home doesn't wait for it
        .onStart { emit(emptyList()) }

    private val charts = MutableStateFlow<AniListChartsData?>(null)

    /** Null until the library is loaded. The charts are added once they're there. */
    val state: StateFlow<State?> = combine(
        continueAnime.map { rows -> rows.map { ContinueEntry(HistoryMedia.Anime, it) } },
        continueManga.map { rows -> rows.map { ContinueEntry(HistoryMedia.Manga, it) } },
        newEpisodes,
        newChapters,
        charts,
    ) { anime, manga, episodes, chapters, aniList ->
        State(
            continueEntries = (anime + manga).sortedByDescending { it.entry.viewedAt },
            newEpisodes = episodes,
            newChapters = chapters,
            charts = aniList,
        )
    }
        .combine(upcomingEpisodes) { state, upcoming -> state.copy(upcomingEpisodes = upcoming) }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), null)

    init {
        loadCharts(forceRefresh = false)
        viewModelScope.launchIO { airingTimes.update() }
    }

    private fun loadCharts(forceRefresh: Boolean) {
        viewModelScope.launch {
            aniListCharts.get(forceRefresh)?.let { charts.value = it }
        }
    }

    /** The anime or manga of the library that [item] is about, or null. Secret ones don't count. */
    suspend fun findInLibrary(media: HistoryMedia, item: AniListMedia): Long? = findInLibrary.await(media, item)

    /** Looks for new episodes and chapters. Returns false if that's already going on. */
    fun updateLibrary(): Boolean {
        loadCharts(forceRefresh = true)
        val anime = AnimeLibraryUpdateJob.startNow(context)
        val manga = MangaLibraryUpdateJob.startNow(context)
        return anime || manga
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

    private fun <T> secretIds(
        categories: List<Category>,
        rows: List<T>,
        entryId: (T) -> Long,
        categoryId: (T) -> Long,
    ): Set<Long> {
        val shown = SecretCategoryFilter.withoutSecretEntries(categories, rows, entryId, categoryId)
        return rows.mapTo(HashSet(), entryId) - shown.mapTo(HashSet(), entryId)
    }

    /** @property continueEntries what was watched and read last, newest first. */
    data class State(
        val continueEntries: List<ContinueEntry>,
        val newEpisodes: List<NewEntry>,
        val newChapters: List<NewEntry>,
        val charts: AniListChartsData?,
        val upcomingEpisodes: List<UpcomingAnime> = emptyList(),
    ) {
        /** The last anime and the last manga, in this order whichever is newer. */
        val heroes: List<ContinueEntry> = HistoryMedia.entries.mapNotNull { media ->
            continueEntries.firstOrNull { it.media == media }
        }

        val otherEntries: List<ContinueEntry> = continueEntries - heroes.toSet()

        val isEmpty: Boolean
            get() = continueEntries.isEmpty() &&
                newEpisodes.isEmpty() &&
                newChapters.isEmpty() &&
                charts == null &&
                upcomingEpisodes.isEmpty()
    }

    data class ContinueEntry(val media: HistoryMedia, val entry: HistoryEntry)

    /**
     * An anime or manga of the library with something new.
     *
     * @property itemName the newest episode or chapter.
     * @property count how many are new.
     */
    data class NewEntry(
        val titleId: Long,
        val title: String,
        val itemName: String,
        val coverData: Any,
        val count: Int,
    )
}
