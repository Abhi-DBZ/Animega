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
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.domain.source.service.SourcePreferences
import eu.kanade.presentation.browse.anime.components.AnimeSourceIcon
import eu.kanade.tachiyomi.animesource.online.AnimeHttpSource
import eu.kanade.tachiyomi.util.system.LocaleHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import mihon.core.navigation.AnimeMigrationListRoute
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.MigrateAnimeSearchRoute
import mihon.feature.migration.config.components.MigrationSourceOption
import mihon.feature.migration.config.components.MigrationSourcePicker
import tachiyomi.domain.source.anime.model.AnimeSource
import tachiyomi.domain.source.anime.service.AnimeSourceManager
import tachiyomi.presentation.core.screens.LoadingScreen

@Composable
fun AnimeMigrationConfigScreen(animeIds: Collection<Long>) {
    val navigator = LocalNavigator.current
    val context = LocalContext.current

    val screenModel = metroViewModel<AnimeMigrationConfigViewModel>()
    val state by screenModel.state.collectAsState()

    var migrationSheetOpen by rememberSaveable { mutableStateOf(false) }

    fun continueMigration(openSheet: Boolean, extraSearchQuery: String?) {
        val animeId = animeIds.singleOrNull()
        if (animeId == null && openSheet) {
            migrationSheetOpen = true
            return
        }
        val route = if (animeId == null) {
            AnimeMigrationListRoute(animeIds, extraSearchQuery)
        } else {
            MigrateAnimeSearchRoute(animeId)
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
        AnimeMigrationConfigScreenSheet(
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
class AnimeMigrationConfigViewModel(
    private val sourceManager: AnimeSourceManager,
    private val sourcePreferences: SourcePreferences,
) : ViewModel() {

    private val mutableState = MutableStateFlow(State())
    val state: StateFlow<State> = mutableState.asStateFlow()

    init {
        initSources()
    }

    private fun initSources() {
        val languages = sourcePreferences.enabledLanguages.get()
        val pinnedSources = sourcePreferences.pinnedAnimeSources.get().mapNotNull { it.toLongOrNull() }
        val includedSources = sourcePreferences.migrationAnimeSources.get()
        val sources = sourceManager.getCatalogueSources()
            .filterIsInstance<AnimeHttpSource>()
            .filter { it.lang in languages }
            .sortedWith(
                compareByDescending<AnimeHttpSource> { it.id in includedSources }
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
            sourcePreferences.migrationAnimeSources.set(includedSourceIds)
            state.copy(includedSourceIds = includedSourceIds)
        }
    }

    fun selectAllEnabled() {
        val languages = sourcePreferences.enabledLanguages.get()
        val disabledSources = sourcePreferences.disabledAnimeSources.get()
            .mapNotNull { it.toLongOrNull() }
        val enabledSourceIds = sourceManager.getCatalogueSources()
            .filterIsInstance<AnimeHttpSource>()
            .filter { it.lang in languages && it.id !in disabledSources }
            .map { it.id }

        mutableState.update { state ->
            val includedSourceIds = (state.includedSourceIds + enabledSourceIds).distinct()
            sourcePreferences.migrationAnimeSources.set(includedSourceIds)
            state.copy(includedSourceIds = includedSourceIds)
        }
    }

    fun selectAllPinned() {
        val pinnedSources = sourcePreferences.pinnedAnimeSources.get().mapNotNull { it.toLongOrNull() }
        mutableState.update { state ->
            val includedSourceIds = (state.includedSourceIds + pinnedSources).distinct()
            sourcePreferences.migrationAnimeSources.set(includedSourceIds)
            state.copy(includedSourceIds = includedSourceIds)
        }
    }

    fun unselectAll() {
        mutableState.update { state ->
            sourcePreferences.migrationAnimeSources.set(emptyList())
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
            sourcePreferences.migrationAnimeSources.set(includedSourceIds)
            state.copy(includedSourceIds = includedSourceIds)
        }
    }

    data class State(
        val isLoading: Boolean = false,
        val sources: List<AnimeSource> = emptyList(),
        val includedSourceIds: List<Long> = emptyList(),
    )
}

private fun AnimeSource.toOption(context: Context) = MigrationSourceOption(
    id = id,
    name = name,
    language = LocaleHelper.getSourceDisplayName(lang, context),
    icon = { AnimeSourceIcon(source = this) },
)

private fun AnimeHttpSource.toDomainSource(): AnimeSource {
    return AnimeSource(
        id = id,
        lang = lang,
        name = name,
        supportsLatest = supportsLatest,
        isStub = false,
    )
}
