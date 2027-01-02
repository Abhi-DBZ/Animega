package eu.kanade.tachiyomi.ui.browse.anime.extension

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.icerock.moko.resources.StringResource
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import eu.kanade.domain.base.BasePreferences
import eu.kanade.domain.extension.anime.interactor.GetAnimeExtensionLanguages
import eu.kanade.domain.extension.anime.interactor.GetAnimeExtensionsByType
import eu.kanade.domain.source.interactor.ToggleLanguage
import eu.kanade.domain.source.service.SourcePreferences
import eu.kanade.presentation.browse.components.ExtensionFilters
import eu.kanade.tachiyomi.animesource.online.AnimeHttpSource
import eu.kanade.tachiyomi.extension.InstallStep
import eu.kanade.tachiyomi.extension.anime.AnimeExtensionManager
import eu.kanade.tachiyomi.extension.anime.model.AnimeExtension
import eu.kanade.tachiyomi.util.system.LocaleHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.WhileSubscribed
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.takeWhile
import kotlinx.coroutines.flow.update
import tachiyomi.core.common.util.lang.launchIO
import tachiyomi.i18n.MR
import kotlin.time.Duration.Companion.seconds

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class AnimeExtensionsViewModel(
    private val context: Context,
    private val preferences: SourcePreferences,
    basePreferences: BasePreferences,
    private val extensionManager: AnimeExtensionManager,
    private val getExtensions: GetAnimeExtensionsByType,
    getLanguages: GetAnimeExtensionLanguages,
    private val toggleLanguage: ToggleLanguage,
) : ViewModel() {

    private val currentDownloads = MutableStateFlow<Map<String, InstallStep>>(hashMapOf())

    // Public so BrowseTab's search bar can observe it without subscribing to the whole state.
    val searchQuery: StateFlow<String?>
        field = MutableStateFlow(null)

    // Public so the tab badge can observe it without subscribing to the whole state.
    val updatesCount = preferences.animeExtensionUpdatesCount.changes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), 0)

    val installedCount: StateFlow<Int> = getExtensions.subscribe()
        .map { (updates, loaded, _, notLoaded) -> updates.size + loaded.size + notLoaded.size }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), 0)

    private val isRefreshing = MutableStateFlow(false)

    /** The addresses of the stores to show the extensions of, empty for all. */
    private val selectedStores = MutableStateFlow(emptySet<String>())

    val filters: StateFlow<ExtensionFilters> = combine(
        getExtensions.subscribe(),
        getLanguages.subscribe(),
        preferences.enabledLanguages.changes(),
        selectedStores,
    ) { extensions, languages, enabledLanguages, selectedStores ->
        val shown = extensions.ofStores(selectedStores)
        ExtensionFilters(
            stores = extensions.stores.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name }),
            selectedStores = selectedStores,
            languages = languages,
            enabledLanguages = enabledLanguages,
            languageCounts = (shown.available + shown.otherLanguages).groupingBy { it.lang }.eachCount(),
        )
    }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), ExtensionFilters())

    /** The extension to install once the user accepted what Cloudstream's can do. */
    val cloudstreamToConfirm: StateFlow<AnimeExtension.Available?>
        field = MutableStateFlow(null)

    private fun extensionMapper(map: Map<String, InstallStep>): (AnimeExtension) -> AnimeExtensionUiModel.Item = {
        AnimeExtensionUiModel.Item(it, map[it.pkgName] ?: InstallStep.Idle)
    }

    @Suppress("LocalVariableName")
    private val listing = combine(
        searchQuery
            .debounce(0.25.seconds)
            .map { searchQueryPredicate(it ?: "") },
        currentDownloads,
        getExtensions.subscribe(),
        selectedStores,
    ) { predicate, downloads, extensions, selectedStores ->
        val (_updates, _loaded, _available, _notLoaded, _otherLanguages) = extensions.ofStores(selectedStores)
        val items = buildMap {
            val updates = _updates.filter(predicate).map(extensionMapper(downloads))
            if (updates.isNotEmpty()) {
                put(AnimeExtensionUiModel.Header.Resource(MR.strings.ext_updates_pending), updates)
            }

            val notLoaded = _notLoaded.filter(predicate).map(extensionMapper(downloads))
            if (notLoaded.isNotEmpty()) {
                put(AnimeExtensionUiModel.Header.Resource(MR.strings.ext_not_loaded), notLoaded)
            }

            val loaded = _loaded.filter(predicate).map(extensionMapper(downloads))
            if (loaded.isNotEmpty()) {
                put(AnimeExtensionUiModel.Header.Resource(MR.strings.ext_installed), loaded)
            }

            val languagesWithExtensions = _available
                .filter(predicate)
                .groupBy { it.lang }
                .toSortedMap(LocaleHelper.comparator)
                .map { (lang, exts) ->
                    AnimeExtensionUiModel.Header.Text(LocaleHelper.getSourceDisplayName(lang, context)) to
                        exts.map(extensionMapper(downloads))
                }
            if (languagesWithExtensions.isNotEmpty()) {
                putAll(languagesWithExtensions)
            }
        }
        Listing(
            items = items,
            hiddenLanguages = _otherLanguages.filter(predicate).groupingBy { it.lang }.eachCount(),
        )
    }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), null)

    val state: StateFlow<State> = combine(
        listing,
        searchQuery,
        isRefreshing,
        preferences.animeExtensionUpdatesCount.changes(),
        basePreferences.extensionInstaller.changes(),
    ) { listing, searchQuery, isRefreshing, updates, installer ->
        State(
            isLoading = listing == null,
            isRefreshing = isRefreshing,
            items = listing?.items.orEmpty(),
            hiddenLanguages = listing?.hiddenLanguages.orEmpty(),
            updates = updates,
            installer = installer,
            searchQuery = searchQuery,
        )
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), State())

    init {
        viewModelScope.launchIO { findAvailableExtensions() }
    }

    fun searchQueryPredicate(query: String): (AnimeExtension) -> Boolean {
        val subqueries = query.split(",")
            .map { it.trim() }
            .filterNot { it.isBlank() }

        if (subqueries.isEmpty()) return { true }

        return { extension ->
            subqueries.any { subquery ->
                if (extension.name.contains(subquery, ignoreCase = true)) return@any true

                when (extension) {
                    is AnimeExtension.Loaded -> extension.sources.any { source ->
                        source.name.contains(subquery, ignoreCase = true) ||
                            (source as? AnimeHttpSource)?.getHomeUrl()?.contains(subquery, ignoreCase = true) == true ||
                            source.id == subquery.toLongOrNull()
                    }

                    is AnimeExtension.Available -> extension.sources.any {
                        it.name.contains(subquery, ignoreCase = true) ||
                            it.baseUrl.contains(subquery, ignoreCase = true) ||
                            it.id == subquery.toLongOrNull()
                    }

                    else -> false
                }
            }
        }
    }

    fun search(query: String?) {
        searchQuery.update { query }
    }

    fun toggleStore(indexUrl: String) {
        selectedStores.update { if (indexUrl in it) it - indexUrl else it + indexUrl }
    }

    fun clearStores() {
        selectedStores.update { emptySet() }
    }

    fun toggleLanguage(language: String) {
        toggleLanguage.await(language)
    }

    fun updateAllExtensions() {
        viewModelScope.launchIO {
            state.value.items.values.flatten()
                .map { it.extension }
                .filterIsInstance<AnimeExtension.Installed>()
                .filter { it.hasUpdate }
                .forEach(::updateExtension)
        }
    }

    fun confirmCloudstream(isAccepted: Boolean) {
        val extension = cloudstreamToConfirm.value ?: return
        cloudstreamToConfirm.value = null
        if (!isAccepted) return
        preferences.cloudstreamWarningAccepted.set(true)
        installExtension(extension)
    }

    fun installExtension(extension: AnimeExtension.Available) {
        if (extension.isCloudstream && !preferences.cloudstreamWarningAccepted.get()) {
            cloudstreamToConfirm.value = extension
            return
        }
        viewModelScope.launchIO {
            extensionManager.installExtension(extension).collectToInstallUpdate(extension)
        }
    }

    fun updateExtension(extension: AnimeExtension.Installed) {
        viewModelScope.launchIO {
            extensionManager.updateExtension(extension).collectToInstallUpdate(extension)
        }
    }

    fun cancelInstallUpdateExtension(extension: AnimeExtension) {
        extensionManager.cancelInstallUpdateExtension(extension)
        removeDownloadState(extension)
    }

    private fun addDownloadState(extension: AnimeExtension, installStep: InstallStep) {
        currentDownloads.update { it + Pair(extension.pkgName, installStep) }
    }

    private fun removeDownloadState(extension: AnimeExtension) {
        currentDownloads.update { it - extension.pkgName }
    }

    private suspend fun Flow<InstallStep>.collectToInstallUpdate(extension: AnimeExtension) =
        this
            .onEach { installStep -> addDownloadState(extension, installStep) }
            .takeWhile { installStep -> installStep != InstallStep.Installed }
            .onCompletion { removeDownloadState(extension) }
            .collect()

    fun uninstallExtension(extension: AnimeExtension.Installed) {
        extensionManager.uninstallExtension(extension)
    }

    fun findAvailableExtensions() {
        viewModelScope.launchIO {
            isRefreshing.update { true }

            extensionManager.findAvailableExtensions()

            // Fake slower refresh so it doesn't seem like it's not doing anything
            delay(1.seconds)

            isRefreshing.update { false }
        }
    }

    fun trustExtension(extension: AnimeExtension.NotLoaded) {
        extensionManager.trust(extension)
    }

    private class Listing(val items: ItemGroups, val hiddenLanguages: Map<String, Int>)

    @Immutable
    data class State(
        val isLoading: Boolean = true,
        val isRefreshing: Boolean = false,
        val items: ItemGroups = mutableMapOf(),
        /** How many more there are in each language that is turned off. */
        val hiddenLanguages: Map<String, Int> = emptyMap(),
        val updates: Int = 0,
        val installer: BasePreferences.ExtensionInstaller? = null,
        val searchQuery: String? = null,
    ) {
        val isEmpty = items.isEmpty() && hiddenLanguages.isEmpty()
    }
}

typealias ItemGroups = Map<AnimeExtensionUiModel.Header, List<AnimeExtensionUiModel.Item>>

object AnimeExtensionUiModel {
    sealed interface Header {
        data class Resource(val textRes: StringResource) : Header
        data class Text(val text: String) : Header
    }

    data class Item(
        val extension: AnimeExtension,
        val installStep: InstallStep,
    )
}
