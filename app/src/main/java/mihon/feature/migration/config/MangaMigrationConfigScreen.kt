package mihon.feature.migration.config

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.domain.source.service.SourcePreferences
import eu.kanade.presentation.browse.manga.components.MangaSourceIcon
import eu.kanade.tachiyomi.source.online.HttpSource
import eu.kanade.tachiyomi.util.system.LocaleHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.MangaMigrationListRoute
import mihon.core.navigation.MigrateMangaSearchRoute
import mihon.feature.migration.config.components.MigrationSourceOption
import mihon.feature.migration.config.components.MigrationSourcePicker
import tachiyomi.core.common.util.lang.launchIO
import tachiyomi.domain.source.manga.model.Source
import tachiyomi.domain.source.manga.service.MangaSourceManager
import tachiyomi.presentation.core.screens.LoadingScreen

@Composable
fun MangaMigrationConfigScreen(mangaIds: Collection<Long>) {
    val navigator = LocalNavigator.current
    val context = LocalContext.current

    val screenModel = metroViewModel<MangaMigrationConfigViewModel>()
    val state by screenModel.state.collectAsState()

    var migrationSheetOpen by rememberSaveable { mutableStateOf(false) }

    fun continueMigration(openSheet: Boolean, extraSearchQuery: String?) {
        val mangaId = mangaIds.singleOrNull()
        if (mangaId == null && openSheet) {
            migrationSheetOpen = true
            return
        }
        val route = if (mangaId == null) {
            MangaMigrationListRoute(mangaIds, extraSearchQuery)
        } else {
            MigrateMangaSearchRoute(mangaId)
        }
        navigator.replace(route)
    }

    if (state.isLoading) {
        LoadingScreen()
        return
    }

    val used = remember(state) {
        val sources = state.sources.associateBy { it.id }
        state.includedSourceIds.distinct().mapNotNull { sources[it]?.toOption(context) }
    }
    val unused = remember(state) {
        state.sources.filter { it.id !in state.includedSourceIds }.map { it.toOption(context) }
    }
    MigrationSourcePicker(
        used = used,
        unused = unused,
        navigateUp = navigator::pop,
        onToggle = screenModel::toggleSource,
        onMove = screenModel::moveSource,
        onSelectEnabled = screenModel::selectAllEnabled,
        onSelectPinned = screenModel::selectAllPinned,
        onSelectNone = screenModel::unselectAll,
        onContinue = { continueMigration(true, null) },
    )

    if (migrationSheetOpen) {
        MangaMigrationConfigScreenSheet(
            onDismissRequest = { migrationSheetOpen = false },
            onStartMigration = { extraSearchQuery ->
                migrationSheetOpen = false
                continueMigration(false, extraSearchQuery)
            },
        )
    }
}

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class MangaMigrationConfigViewModel(
    private val sourceManager: MangaSourceManager,
    private val sourcePreferences: SourcePreferences,
) : ViewModel() {

    private val mutableState = MutableStateFlow(State())
    val state: StateFlow<State> = mutableState.asStateFlow()

    init {
        viewModelScope.launchIO {
            initSources()
        }
    }

    private suspend fun initSources() {
        val languages = sourcePreferences.enabledLanguages.get()
        val pinnedSources = sourcePreferences.pinnedMangaSources.get().mapNotNull { it.toLongOrNull() }
        val includedSources = sourcePreferences.migrationMangaSources.get()
        val sources = sourceManager.getCatalogueSources()
            .filterIsInstance<HttpSource>()
            .filter { it.lang in languages }
            .sortedWith(
                compareByDescending<HttpSource> { it.id in includedSources }
                    .thenByDescending { it.id in pinnedSources }
                    .thenBy { it.name }
                    .thenBy { it.lang },
            )
            .map { it.toDomainSource() }

        mutableState.update {
            it.copy(
                sources = sources,
                includedSourceIds = includedSources,
            )
        }
    }

    fun toggleSource(sourceId: Long) {
        mutableState.update { state ->
            val includedSourceIds = if (sourceId in state.includedSourceIds) {
                state.includedSourceIds - sourceId
            } else {
                state.includedSourceIds + sourceId
            }
            sourcePreferences.migrationMangaSources.set(includedSourceIds)
            state.copy(includedSourceIds = includedSourceIds)
        }
    }

    fun selectAllEnabled() {
        viewModelScope.launchIO {
            val languages = sourcePreferences.enabledLanguages.get()
            val disabledSources = sourcePreferences.disabledMangaSources.get()
                .mapNotNull { it.toLongOrNull() }
            val enabledSourceIds = sourceManager.getCatalogueSources()
                .filterIsInstance<HttpSource>()
                .filter { it.lang in languages && it.id !in disabledSources }
                .map { it.id }

            mutableState.update { state ->
                val includedSourceIds = (state.includedSourceIds + enabledSourceIds).distinct()
                sourcePreferences.migrationMangaSources.set(includedSourceIds)
                state.copy(includedSourceIds = includedSourceIds)
            }
        }
    }

    fun selectAllPinned() {
        val pinnedSources = sourcePreferences.pinnedMangaSources.get().mapNotNull { it.toLongOrNull() }
        mutableState.update { state ->
            val includedSourceIds = (state.includedSourceIds + pinnedSources).distinct()
            sourcePreferences.migrationMangaSources.set(includedSourceIds)
            state.copy(includedSourceIds = includedSourceIds)
        }
    }

    fun unselectAll() {
        mutableState.update { state ->
            sourcePreferences.migrationMangaSources.set(emptyList())
            state.copy(includedSourceIds = emptyList())
        }
    }

    /** Puts the source where the one with [toId] is in the order the sources are searched. */
    fun moveSource(sourceId: Long, toId: Long) {
        mutableState.update { state ->
            val includedSourceIds = state.includedSourceIds.toMutableList()
            val index = includedSourceIds.indexOf(toId)
            if (index == -1 || !includedSourceIds.remove(sourceId)) return@update state
            includedSourceIds.add(index, sourceId)
            sourcePreferences.migrationMangaSources.set(includedSourceIds)
            state.copy(includedSourceIds = includedSourceIds)
        }
    }

    data class State(
        val isLoading: Boolean = false,
        val sources: List<Source> = emptyList(),
        val includedSourceIds: List<Long> = emptyList(),
    )
}

private fun Source.toOption(context: Context) = MigrationSourceOption(
    id = id,
    name = name,
    language = LocaleHelper.getSourceDisplayName(lang, context),
    icon = { MangaSourceIcon(source = this) },
)

private fun HttpSource.toDomainSource(): Source {
    return Source(
        id = id,
        lang = lang,
        name = name,
        supportsLatest = supportsLatest,
        isStub = false,
    )
}
