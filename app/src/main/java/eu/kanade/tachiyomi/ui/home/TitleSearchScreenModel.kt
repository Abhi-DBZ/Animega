package eu.kanade.tachiyomi.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import eu.kanade.domain.base.BasePreferences
import eu.kanade.domain.history.HistoryMedia
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.domain.ui.model.parseRecentSearches
import eu.kanade.domain.ui.model.toRecentSearchesPreference
import eu.kanade.domain.ui.model.withRecentSearch
import eu.kanade.domain.ui.model.withoutRecentSearch
import eu.kanade.tachiyomi.data.anilist.FindInLibrary
import eu.kanade.tachiyomi.data.anilist.TitleSearch
import eu.kanade.tachiyomi.data.home.AniListMedia
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import kotlin.time.Duration.Companion.milliseconds

/** Searches AniList while the user types. */
@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class TitleSearchScreenModel(
    private val titleSearch: TitleSearch,
    private val findInLibrary: FindInLibrary,
    uiPreferences: UiPreferences,
    private val basePreferences: BasePreferences,
) : ViewModel() {

    private val recentPreference = uiPreferences.recentTitleSearches
    val recentSearches: StateFlow<List<String>> = recentPreference.changes()
        .map(::parseRecentSearches)
        .stateIn(viewModelScope, SharingStarted.Eagerly, parseRecentSearches(recentPreference.get()))

    private val mutableQuery = MutableStateFlow("")
    val query: StateFlow<String> = mutableQuery.asStateFlow()

    private val mutableState = MutableStateFlow<State>(State.Empty)
    val state: StateFlow<State> = mutableState.asStateFlow()

    private val attempts = MutableStateFlow(0)

    init {
        viewModelScope.launch {
            combine(mutableQuery.map { it.trim() }.distinctUntilChanged(), attempts) { text, _ -> text }
                .collectLatest(::search)
        }
    }

    fun setQuery(text: String) {
        mutableQuery.value = text
    }

    /** Keeps what is searched for now, once it's clear that it was typed to the end. */
    fun rememberSearch() {
        val text = mutableQuery.value.trim()
        if (text.length < MIN_LENGTH || basePreferences.incognitoMode.get()) return
        changeRecentSearches { it.withRecentSearch(text) }
    }

    fun forgetSearch(text: String) = changeRecentSearches { it.withoutRecentSearch(text) }

    fun forgetAllSearches() = recentPreference.delete()

    private fun changeRecentSearches(change: (List<String>) -> List<String>) {
        recentPreference.set(change(parseRecentSearches(recentPreference.get())).toRecentSearchesPreference())
    }

    fun retry() = attempts.update { it + 1 }

    private suspend fun search(text: String) {
        if (text.length < MIN_LENGTH) {
            mutableState.value = State.Empty
            return
        }
        // What was found before stays until there is something new
        if (mutableState.value !is State.Found) mutableState.value = State.Loading
        delay(TYPING_PAUSE)
        mutableState.value = try {
            val results = titleSearch.find(text)
            State.Found(
                results = results.anime.toResults(HistoryMedia.Anime) + results.manga.toResults(HistoryMedia.Manga),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logcat(LogPriority.WARN, e) { "Failed to search AniList" }
            State.Failed
        }
    }

    private suspend fun List<AniListMedia>.toResults(media: HistoryMedia): List<Result> {
        val libraryIds = findInLibrary.await(media, this)
        return map { Result(media, it, libraryIds[it.id]) }
    }

    sealed interface State {
        /** Nothing to search for yet. */
        data object Empty : State
        data object Loading : State
        data object Failed : State
        data class Found(val results: List<Result>) : State
    }

    /** @property libraryId null if it isn't in the library. */
    data class Result(val media: HistoryMedia, val item: AniListMedia, val libraryId: Long?)
}

private const val MIN_LENGTH = 2
private val TYPING_PAUSE = 500.milliseconds
