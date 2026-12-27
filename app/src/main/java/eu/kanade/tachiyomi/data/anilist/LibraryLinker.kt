package eu.kanade.tachiyomi.data.anilist

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.domain.history.HistoryMedia
import eu.kanade.domain.track.anime.interactor.AddAnimeTracks
import eu.kanade.domain.track.manga.interactor.AddMangaTracks
import eu.kanade.tachiyomi.data.track.TrackerManager
import eu.kanade.tachiyomi.data.track.anilist.AnilistApi
import eu.kanade.tachiyomi.data.track.model.AnimeTrackSearch
import eu.kanade.tachiyomi.data.track.model.MangaTrackSearch
import eu.kanade.tachiyomi.ui.library.SecretCategoryFilter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import logcat.LogPriority
import tachiyomi.core.common.util.lang.launchIO
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.category.anime.interactor.GetAnimeCategories
import tachiyomi.domain.category.manga.interactor.GetMangaCategories
import tachiyomi.domain.entries.anime.interactor.GetAnime
import tachiyomi.domain.entries.anime.interactor.GetLibraryAnime
import tachiyomi.domain.entries.anime.model.asAnimeCover
import tachiyomi.domain.entries.manga.interactor.GetLibraryManga
import tachiyomi.domain.entries.manga.model.asMangaCover
import tachiyomi.domain.track.anime.interactor.GetAnimeTracks
import tachiyomi.domain.track.manga.interactor.GetMangaTracks
import kotlin.time.Duration.Companion.seconds

/**
 * Links the whole library with AniList: first finds a match for each title that isn't linked yet, then links those
 * the user agrees with. It goes on while the user is on another page.
 */
@Inject
@SingleIn(AppScope::class)
class LibraryLinker(
    private val scope: CoroutineScope,
    private val lookup: AniListLookup,
    private val trackerManager: TrackerManager,
    private val getLibraryAnime: GetLibraryAnime,
    private val getLibraryManga: GetLibraryManga,
    private val getAnimeCategories: GetAnimeCategories,
    private val getMangaCategories: GetMangaCategories,
    private val getAnimeTracks: GetAnimeTracks,
    private val getMangaTracks: GetMangaTracks,
    private val getAnime: GetAnime,
    private val addAnimeTracks: AddAnimeTracks,
    private val addMangaTracks: AddMangaTracks,
) {

    private val _state = MutableStateFlow<State>(State.Idle)
    val state: StateFlow<State> = _state.asStateFlow()

    private var job: Job? = null

    /** Looks for matches. Nothing is saved yet. */
    fun findMatches() {
        if (job?.isActive == true) return
        _state.value = State.Searching(done = 0, total = 0)
        job = scope.launchIO {
            try {
                val anime = unlinkedAnime()
                val manga = unlinkedManga()
                val total = anime.size + manga.size
                val entries = mutableListOf<Entry>()
                (anime.chunked(AniListLookup.MAX_TITLES) + manga.chunked(AniListLookup.MAX_TITLES)).forEach { chunk ->
                    _state.value = State.Searching(done = entries.size, total = total)
                    val results = lookup.search(
                        titles = chunk.map { it.title },
                        isAnime = chunk.first().media == HistoryMedia.Anime,
                    )
                    entries += chunk.zip(results) { title, found ->
                        val match = found.clearMatch(title.title)
                        Entry(
                            title = title,
                            match = match ?: found.firstOrNull(),
                            isClear = match != null,
                            isSelected = match != null,
                        )
                    }
                }
                _state.value = State.Ready(entries.sortedBy { it.title.title.lowercase() })
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logcat(LogPriority.WARN, e) { "Failed to match the library with AniList" }
                _state.value = State.Failed
            }
        }
    }

    fun toggle(entry: Entry) {
        _state.update { state ->
            if (state !is State.Ready) return@update state
            state.copy(
                entries = state.entries.map {
                    if (it.title == entry.title) it.copy(isSelected = !it.isSelected) else it
                },
            )
        }
    }

    /** Adds the chosen titles to the user's AniList. */
    fun linkSelected() {
        val chosen = (_state.value as? State.Ready)?.entries.orEmpty().filter { it.isSelected && it.match != null }
        if (chosen.isEmpty() || job?.isActive == true) return
        _state.value = State.Linking(done = 0, total = chosen.size)
        job = scope.launchIO {
            val failed = mutableListOf<Title>()
            var failuresInARow = 0
            chosen.forEachIndexed { index, entry ->
                _state.value = State.Linking(done = index, total = chosen.size)
                // Without a connection the rest would only fail one by one
                val isLinked = failuresInARow < MAX_FAILURES_IN_A_ROW && linkWithRetry(entry)
                if (isLinked) {
                    failuresInARow = 0
                } else {
                    failuresInARow++
                    failed += entry.title
                }
            }
            _state.value = State.Done(linked = chosen.size - failed.size, failed = failed)
        }
    }

    /** Back to the start, unless something is going on. */
    fun reset() {
        if (job?.isActive != true) _state.value = State.Idle
    }

    fun cancelSearch() {
        if (_state.value !is State.Searching) return
        job?.cancel()
        job = null
        _state.value = State.Idle
    }

    private suspend fun linkWithRetry(entry: Entry): Boolean {
        if (link(entry)) return true
        // Most likely too many requests at once
        delay(RETRY_DELAY)
        return link(entry)
    }

    private suspend fun link(entry: Entry): Boolean {
        val match = entry.match ?: return false
        val aniList = trackerManager.aniList
        return try {
            when (entry.title.media) {
                HistoryMedia.Anime -> {
                    val anime = getAnime.await(entry.title.id) ?: return false
                    val track = AnimeTrackSearch.create(aniList.id).apply {
                        anime_id = anime.id
                        remote_id = match.id
                        title = match.title
                        total_episodes = match.episodes ?: 0
                        tracking_url = AnilistApi.animeUrl(match.id)
                    }
                    addAnimeTracks.bind(aniList, track, anime)
                }

                HistoryMedia.Manga -> {
                    val track = MangaTrackSearch.create(aniList.id).apply {
                        manga_id = entry.title.id
                        remote_id = match.id
                        title = match.title
                        total_chapters = match.chapters ?: 0
                        tracking_url = AnilistApi.mangaUrl(match.id)
                    }
                    addMangaTracks.bind(aniList, track, entry.title.id)
                }
            }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logcat(LogPriority.WARN, e) { "Failed to link with AniList" }
            false
        }
    }

    // Titles in secret categories are left out, as a list on AniList can be seen by others

    private suspend fun unlinkedAnime(): List<Title> {
        val linked = getAnimeTracks.await().filter { it.trackerId == TrackerManager.ANILIST }.map { it.animeId }.toSet()
        return SecretCategoryFilter
            .withoutSecretEntries(getAnimeCategories.await(), getLibraryAnime.await(), { it.id }, { it.category })
            .distinctBy { it.id }
            .filterNot { it.id in linked }
            .map { Title(HistoryMedia.Anime, it.id, it.anime.title, it.anime.asAnimeCover()) }
    }

    private suspend fun unlinkedManga(): List<Title> {
        val linked = getMangaTracks.await().filter { it.trackerId == TrackerManager.ANILIST }.map { it.mangaId }.toSet()
        return SecretCategoryFilter
            .withoutSecretEntries(getMangaCategories.await(), getLibraryManga.await(), { it.id }, { it.category })
            .distinctBy { it.id }
            .filterNot { it.id in linked }
            .map { Title(HistoryMedia.Manga, it.id, it.manga.title, it.manga.asMangaCover()) }
    }

    sealed interface State {
        data object Idle : State
        data class Searching(val done: Int, val total: Int) : State
        data class Ready(val entries: List<Entry>) : State
        data class Linking(val done: Int, val total: Int) : State
        data class Done(val linked: Int, val failed: List<Title>) : State

        /** AniList couldn't be asked. */
        data object Failed : State
    }

    data class Title(val media: HistoryMedia, val id: Long, val title: String, val cover: Any)

    /**
     * @property match what AniList found, or null if there was nothing.
     * @property isClear whether [match] has the same name. Otherwise it's only the best guess.
     */
    data class Entry(val title: Title, val match: AniListTitle?, val isClear: Boolean, val isSelected: Boolean)
}

private const val MAX_FAILURES_IN_A_ROW = 3
private val RETRY_DELAY = 20.seconds
