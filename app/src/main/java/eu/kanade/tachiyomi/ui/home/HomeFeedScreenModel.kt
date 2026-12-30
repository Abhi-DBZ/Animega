package eu.kanade.tachiyomi.ui.home

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import eu.kanade.domain.history.HistoryMedia
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.domain.ui.model.HomeSection
import eu.kanade.domain.ui.model.HomeSectionChoice
import eu.kanade.domain.ui.model.parseHomeSections
import eu.kanade.domain.ui.model.toPreference
import eu.kanade.tachiyomi.data.anilist.AiringTimes
import eu.kanade.tachiyomi.data.anilist.AniListPages
import eu.kanade.tachiyomi.data.anilist.FindInLibrary
import eu.kanade.tachiyomi.data.home.AniListCharts
import eu.kanade.tachiyomi.data.home.AniListChartsData
import eu.kanade.tachiyomi.data.home.AniListMedia
import eu.kanade.tachiyomi.data.library.anime.AnimeLibraryUpdateJob
import eu.kanade.tachiyomi.data.library.manga.MangaLibraryUpdateJob
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.WhileSubscribed
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn
import logcat.LogPriority
import mihon.domain.calendar.DAYS_PER_WEEK
import mihon.domain.upcoming.anime.interactor.GetUpcomingAnime
import mihon.domain.upcoming.anime.model.UpcomingAnime
import tachiyomi.core.common.util.lang.launchIO
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.upcoming.service.UpcomingPreferences
import tachiyomi.domain.updates.anime.interactor.GetAnimeUpdates
import tachiyomi.domain.updates.manga.interactor.GetMangaUpdates
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds

private const val NEW_LIMIT = 20

/** How many of the titles used last are tried until AniList has suggestions for one. */
private const val SUGGESTION_CANDIDATES = 3
private const val MIN_SUGGESTIONS = 3

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class HomeFeedScreenModel(
    private val context: Context,
    getContinueEntries: GetContinueEntries,
    secretEntries: SecretEntries,
    getAnimeUpdates: GetAnimeUpdates,
    getMangaUpdates: GetMangaUpdates,
    private val findInLibrary: FindInLibrary,
    private val aniListCharts: AniListCharts,
    private val aniListPages: AniListPages,
    private val getAiringWeek: GetAiringWeek,
    private val airingTimes: AiringTimes,
    private val getUpcomingAnime: GetUpcomingAnime,
    upcomingPreferences: UpcomingPreferences,
    private val uiPreferences: UiPreferences,
) : ViewModel() {

    private val newSince = (Clock.System.now() - 30.days).toEpochMilliseconds()

    private val newEpisodes: Flow<List<NewEntry>> = combine(
        getAnimeUpdates.subscribe(seen = false, after = newSince).distinctUntilChanged(),
        secretEntries.anime,
    ) { updates, secret ->
        updates.filterNot { it.animeId in secret }
            .sortedByDescending { it.dateFetch }
            .groupBy { it.animeId }
            .map { (id, items) ->
                val latest = items.first()
                NewEntry(id, latest.animeTitle, latest.episodeName, latest.coverData, items.size)
            }
            .take(NEW_LIMIT)
    }

    private val newChapters: Flow<List<NewEntry>> = combine(
        getMangaUpdates.subscribe(read = false, after = newSince).distinctUntilChanged(),
        secretEntries.manga,
    ) { updates, secret ->
        updates.filterNot { it.mangaId in secret }
            .sortedByDescending { it.dateFetch }
            .groupBy { it.mangaId }
            .map { (id, items) ->
                val latest = items.first()
                NewEntry(id, latest.mangaTitle, latest.chapterName, latest.coverData, items.size)
            }
            .take(NEW_LIMIT)
    }

    /** The first day of the calendar. Home can stay open for longer than a day. */
    private val today = MutableStateFlow(Clock.System.todayIn(TimeZone.currentSystemDefault()))

    /** What airs in the days Home shows, for the categories chosen on the calendar page. */
    private val upcomingEpisodes: Flow<List<UpcomingAnime>> = combine(
        upcomingPreferences.animeFilterExcludedCategories.changes(),
        upcomingPreferences.animeFilterIncludedCategories.changes(),
        today,
    ) { excluded, included, today -> Triple(excluded, included, today) }
        .flatMapLatest { (excluded, included, today) ->
            val end = today.plus(DAYS_PER_WEEK, DateTimeUnit.DAY)
            getUpcomingAnime.subscribe(excludedCategories = excluded, includedCategories = included)
                .map { upcoming -> upcoming.filter { it.releaseDate < end } }
        }
        .combine(secretEntries.anime) { upcoming, secret -> upcoming.filter { it.anime.id !in secret } }
        .distinctUntilChanged()
        // The rest of Home doesn't wait for it
        .onStart { emit(emptyList()) }

    private val sections: Flow<List<HomeSectionChoice>> = uiPreferences.homeSections.changes()
        .distinctUntilChanged()
        .map(::parseHomeSections)

    private val charts = MutableStateFlow(FromAniList<AniListChartsData>())
    private val airingWeek = MutableStateFlow(FromAniList<List<AiringItem>>())
    private val suggestions = MutableStateFlow<Suggestions?>(null)

    private var suggestionsJob: Job? = null
    private var suggestedFor: List<Pair<HistoryMedia, String>> = emptyList()

    /** Null until the library is loaded. What comes from AniList is added once it's there. */
    val state: StateFlow<State?> = combine(
        getContinueEntries.subscribe(),
        newEpisodes,
        newChapters,
        upcomingEpisodes,
        sections,
    ) { continueEntries, episodes, chapters, upcoming, sectionChoices ->
        State(
            continueEntries = continueEntries,
            newEpisodes = episodes,
            newChapters = chapters,
            upcomingEpisodes = upcoming,
            sections = sectionChoices,
        )
    }
        .onEach(::updateSuggestions)
        .combine(charts) { state, charts -> state.copy(charts = charts) }
        .combine(airingWeek) { state, week -> state.copy(airingWeek = week) }
        .combine(suggestions) { state, suggestions -> state.copy(suggestions = suggestions) }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), null)

    init {
        loadCharts(forceRefresh = false)
        viewModelScope.launch {
            sections.map { it.isShown(HomeSection.Calendar) }
                .distinctUntilChanged()
                .combine(today) { isShown, _ -> isShown }
                .collectLatest { if (it) loadAiringWeek() }
        }
        viewModelScope.launchIO { airingTimes.update() }
    }

    private fun loadCharts(forceRefresh: Boolean) {
        viewModelScope.launch {
            val loaded = aniListCharts.get(forceRefresh)
            charts.update { FromAniList(loaded ?: it.data, isLoading = false) }
        }
    }

    private suspend fun loadAiringWeek() {
        val loaded = orNull("the airing week") { getAiringWeek.await() }
        airingWeek.update { FromAniList(loaded ?: it.data, isLoading = false) }
    }

    fun retryAiringWeek() {
        airingWeek.update { it.copy(isLoading = true) }
        viewModelScope.launch { loadAiringWeek() }
    }

    /** Loads the calendar again once a new day starts. */
    fun setToday(day: LocalDate) {
        today.value = day
    }

    /** Asks for new suggestions once something else was watched or read. */
    private fun updateSuggestions(state: State) {
        val titles = if (state.sections.isShown(HomeSection.Suggestions)) {
            state.continueEntries.take(SUGGESTION_CANDIDATES).map { it.media to it.entry.title }
        } else {
            emptyList()
        }
        if (titles == suggestedFor) return
        suggestedFor = titles
        suggestionsJob?.cancel()
        suggestionsJob = viewModelScope.launch {
            suggestions.value = titles.firstNotNullOfOrNull { (media, title) -> loadSuggestions(media, title) }
        }
    }

    private suspend fun loadSuggestions(media: HistoryMedia, title: String): Suggestions? {
        val items = orNull("suggestions") { aniListPages.suggestions(title, isAnime = media == HistoryMedia.Anime) }
            ?: return null
        val libraryIds = findInLibrary.await(media, items)
        return Suggestions(media, title, items.filterNot { it.id in libraryIds })
            .takeIf { it.items.size >= MIN_SUGGESTIONS }
    }

    private suspend fun <T> orNull(name: String, load: suspend () -> T): T? {
        return try {
            load()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logcat(LogPriority.WARN, e) { "Failed to load $name for Home" }
            null
        }
    }

    /** The anime or manga of the library that [item] is about, or null. Secret ones don't count. */
    suspend fun findInLibrary(media: HistoryMedia, item: AniListMedia): Long? = findInLibrary.await(media, item)

    /** Looks for new episodes and chapters. Returns false if that's already going on. */
    fun updateLibrary(): Boolean {
        loadCharts(forceRefresh = true)
        if (state.value?.sections?.isShown(HomeSection.Calendar) == true) {
            viewModelScope.launch { loadAiringWeek() }
        }
        if (suggestions.value == null) {
            suggestedFor = emptyList()
            state.value?.let(::updateSuggestions)
        }
        val anime = AnimeLibraryUpdateJob.startNow(context)
        val manga = MangaLibraryUpdateJob.startNow(context)
        return anime || manga
    }

    fun setSections(sections: List<HomeSectionChoice>) = uiPreferences.homeSections.set(sections.toPreference())

    fun resetSections() = uiPreferences.homeSections.delete()

    private fun List<HomeSectionChoice>.isShown(section: HomeSection) = any { it.section == section && it.isShown }

    /**
     * @property continueEntries what was watched and read last, newest first.
     * @property suggestions null if there are none.
     */
    data class State(
        val continueEntries: List<ContinueEntry>,
        val newEpisodes: List<NewEntry>,
        val newChapters: List<NewEntry>,
        val upcomingEpisodes: List<UpcomingAnime>,
        val sections: List<HomeSectionChoice>,
        val charts: FromAniList<AniListChartsData> = FromAniList(),
        val airingWeek: FromAniList<List<AiringItem>> = FromAniList(),
        val suggestions: Suggestions? = null,
    ) {
        /** The last anime and the last manga, in this order whichever is newer. */
        val heroes: List<ContinueEntry> = HistoryMedia.entries.mapNotNull { media ->
            continueEntries.firstOrNull { it.media == media }
        }

        val otherEntries: List<ContinueEntry> = continueEntries - heroes.toSet()

        private val hasNothing: Boolean
            get() = continueEntries.isEmpty() &&
                newEpisodes.isEmpty() &&
                newChapters.isEmpty() &&
                upcomingEpisodes.isEmpty() &&
                charts.data == null

        /** There is nothing to show yet, but there will be. */
        val isLoading: Boolean get() = hasNothing && charts.isLoading

        val isEmpty: Boolean get() = hasNothing && !charts.isLoading
    }

    /** @property data null until it's loaded, and also after that if AniList couldn't be asked. */
    data class FromAniList<T>(val data: T? = null, val isLoading: Boolean = true)

    /** What people like who like [title], without what's in the library already. */
    data class Suggestions(val media: HistoryMedia, val title: String, val items: List<AniListMedia>)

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
