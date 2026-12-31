package eu.kanade.presentation.more.settings.screen

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import eu.kanade.presentation.components.RowText
import eu.kanade.presentation.components.SearchToolbar
import eu.kanade.presentation.components.aboveKeyboard
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.screen.advanced.SettingsFileNamesScreen
import eu.kanade.presentation.more.settings.screen.advanced.SettingsLogsScreen
import eu.kanade.presentation.more.settings.screen.advanced.SettingsNetworkScreen
import eu.kanade.presentation.more.settings.screen.appearance.SettingsCoversScreen
import eu.kanade.presentation.more.settings.screen.appearance.SettingsNavigationStyleScreen
import eu.kanade.presentation.more.settings.screen.appearance.SettingsTitlePagesScreen
import eu.kanade.presentation.more.settings.screen.downloads.SettingsAutoDownloadScreen
import eu.kanade.presentation.more.settings.screen.downloads.SettingsDownloadConversionScreen
import eu.kanade.presentation.more.settings.screen.downloads.SettingsDownloadServersScreen
import eu.kanade.presentation.more.settings.screen.library.SettingsLibrarySwipesScreen
import eu.kanade.presentation.more.settings.screen.library.SettingsLibraryUpdatesScreen
import eu.kanade.presentation.more.settings.screen.player.PlayerSettingsAdvancedScreen
import eu.kanade.presentation.more.settings.screen.player.PlayerSettingsAudioScreen
import eu.kanade.presentation.more.settings.screen.player.PlayerSettingsCastMoreScreen
import eu.kanade.presentation.more.settings.screen.player.PlayerSettingsCastScreen
import eu.kanade.presentation.more.settings.screen.player.PlayerSettingsDecoderScreen
import eu.kanade.presentation.more.settings.screen.player.PlayerSettingsGesturesScreen
import eu.kanade.presentation.more.settings.screen.player.PlayerSettingsMoreScreen
import eu.kanade.presentation.more.settings.screen.player.PlayerSettingsPlayerScreen
import eu.kanade.presentation.more.settings.screen.player.PlayerSettingsServersMoreScreen
import eu.kanade.presentation.more.settings.screen.player.PlayerSettingsServersScreen
import eu.kanade.presentation.more.settings.screen.player.PlayerSettingsStoredScreen
import eu.kanade.presentation.more.settings.screen.player.PlayerSettingsSubtitleScreen
import eu.kanade.presentation.more.settings.screen.reader.SettingsReaderControlsScreen
import eu.kanade.presentation.more.settings.screen.reader.SettingsReaderEInkScreen
import eu.kanade.presentation.more.settings.screen.reader.SettingsReaderLongStripScreen
import eu.kanade.presentation.more.settings.screen.reader.SettingsReaderPagedScreen
import eu.kanade.presentation.more.settings.widget.PreferenceCard
import eu.kanade.presentation.more.settings.widget.groupedRowShape
import mihon.core.navigation.LocalBackButtonVisibility
import mihon.core.navigation.LocalNavigator
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.theme.accent

@Composable
fun SettingsSearchScreen(isPlayer: Boolean = false) {
    val navigator = LocalNavigator.current
    val softKeyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val listState = rememberLazyListState()

    // Hide keyboard on change screen
    DisposableEffect(Unit) {
        onDispose {
            softKeyboardController?.hide()
        }
    }

    // Hide keyboard on outside text field is touched
    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) {
            focusManager.clearFocus()
        }
    }

    var query by rememberSaveable { mutableStateOf("") }
    Scaffold(
        topBar = {
            SearchToolbar(
                searchQuery = query,
                onChangeSearchQuery = { query = it.orEmpty() },
                onClickCloseSearch = if (LocalBackButtonVisibility.current) {
                    { navigator.pop() }
                } else {
                    null
                },
                placeholderText = stringResource(
                    if (isPlayer) AYMR.strings.action_search_player_settings else MR.strings.action_search_settings,
                ),
            )
        },
    ) { contentPadding ->
        SearchResult(
            searchKey = query,
            isPlayer = isPlayer,
            listState = listState,
            contentPadding = contentPadding.aboveKeyboard(),
        ) { result ->
            SearchableSettings.highlightKey = result.highlightKey
            navigator.replace(result.route)
        }
    }
}

@Composable
private fun SearchResult(
    searchKey: String,
    isPlayer: Boolean,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues = PaddingValues(),
    onItemClick: (SearchResultItem) -> Unit,
) {
    if (searchKey.isEmpty()) return

    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr

    val index = if (isPlayer) getPlayerIndex() else getIndex() + getPlayerIndex()
    val result by produceState<List<SearchResultItem>?>(initialValue = null, searchKey) {
        value = index.asSequence()
            .flatMap { settingsData ->
                settingsData.contents.asSequence()
                    // Only search from enabled prefs and one with valid title
                    .filter { it.enabled && it.title.isNotBlank() }
                    // Flatten items contained inside *enabled* PreferenceGroup
                    .flatMap { p ->
                        when (p) {
                            is Preference.PreferenceGroup -> {
                                if (p.enabled) {
                                    p.preferenceItems.asSequence()
                                        .filter { it.enabled && it.title.isNotBlank() }
                                        .map { p.title to it }
                                } else {
                                    emptySequence()
                                }
                            }

                            is Preference.PreferenceItem<*> -> sequenceOf(null to p)
                        }
                    }
                    // Don't show info preference
                    .filterNot { it.second is Preference.PreferenceItem.InfoPreference }
                    // Filter by search query
                    .filter { (_, p) ->
                        val inTitle = p.title.contains(searchKey, true)
                        val inSummary = p.subtitle?.contains(searchKey, true) ?: false
                        inTitle || inSummary
                    }
                    // Map result data
                    .map { (categoryTitle, p) ->
                        SearchResultItem(
                            route = settingsData.route,
                            title = p.title,
                            breadcrumbs = getLocalizedBreadcrumb(
                                nodes = buildList {
                                    add(settingsData.title)
                                    if (categoryTitle != null) add(categoryTitle)
                                },
                                isLtr = isLtr,
                            ),
                            highlightKey = p.title,
                            isPlayerSetting = settingsData.playerSettings,
                        )
                    }
            }
            .take(MAX_RESULTS)
            .toList()
    }

    Crossfade(
        targetState = result,
        label = "results",
    ) {
        when {
            it == null -> {}

            it.isEmpty() -> {
                EmptyScreen(stringResource(MR.strings.no_results_found))
            }

            else -> {
                LazyColumn(
                    modifier = modifier.fillMaxSize(),
                    state = listState,
                    contentPadding = contentPadding,
                ) {
                    it.groupBy(SearchResultItem::isPlayerSetting).forEach { (isPlayerSetting, items) ->
                        item(key = "header-$isPlayerSetting") {
                            Text(
                                text = stringResource(
                                    if (isPlayerSetting) {
                                        AYMR.strings.label_player_settings
                                    } else {
                                        MR.strings.label_settings
                                    },
                                ),
                                modifier = Modifier.padding(start = 24.dp, top = 12.dp, end = 24.dp, bottom = 8.dp),
                                color = MaterialTheme.colorScheme.accent,
                                style = MaterialTheme.typography.titleSmall,
                            )
                        }
                        itemsIndexed(items) { index, item ->
                            PreferenceCard(
                                shape = groupedRowShape(isFirst = index == 0, isLast = index == items.lastIndex),
                            ) {
                                RowText(
                                    title = item.title,
                                    subtitle = item.breadcrumbs,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onItemClick(item) }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
@NonRestartableComposable
private fun getIndex() = settingScreens
    .map { screen ->
        SettingsData(
            title = stringResource(screen.getTitleRes()),
            route = screen,
            contents = screen.getPreferences(),
        )
    }

@Composable
@NonRestartableComposable
private fun getPlayerIndex() = playerSettingScreens
    .map { screen ->
        SettingsData(
            title = stringResource(screen.getTitleRes()),
            route = screen,
            contents = screen.getPreferences(),
            playerSettings = true,
        )
    }

private fun getLocalizedBreadcrumb(nodes: List<String>, isLtr: Boolean): String {
    return if (isLtr) {
        // This locale reads left to right.
        nodes.joinToString(" › ")
    } else {
        // This locale reads right to left.
        nodes.reversed().joinToString(" ‹ ")
    }
}

private val playerSettingScreens: List<SearchableSettings> = listOf(
    PlayerSettingsPlayerScreen,
    PlayerSettingsCastScreen,
    PlayerSettingsCastMoreScreen,
    PlayerSettingsServersScreen,
    PlayerSettingsServersMoreScreen,
    PlayerSettingsStoredScreen,
    PlayerSettingsMoreScreen,
    PlayerSettingsGesturesScreen,
    PlayerSettingsDecoderScreen,
    PlayerSettingsSubtitleScreen,
    PlayerSettingsAudioScreen,
    PlayerSettingsAdvancedScreen,
)

private val settingScreens: List<SearchableSettings> = listOf(
    SettingsAppearanceScreen,
    SettingsCoversScreen,
    SettingsNavigationStyleScreen,
    SettingsTitlePagesScreen,
    SettingsLibraryScreen,
    SettingsLibraryUpdatesScreen,
    SettingsLibrarySwipesScreen,
    SettingsReaderScreen,
    SettingsReaderPagedScreen,
    SettingsReaderLongStripScreen,
    SettingsReaderControlsScreen,
    SettingsReaderEInkScreen,
    SettingsDownloadScreen,
    SettingsAutoDownloadScreen,
    SettingsDownloadConversionScreen,
    SettingsDownloadServersScreen,
    SettingsTrackingScreen,
    SettingsBrowseScreen,
    SettingsDataScreen,
    SettingsSecurityScreen,
    SettingsAdvancedScreen,
    SettingsNetworkScreen,
    SettingsFileNamesScreen,
    SettingsLogsScreen,
)

private data class SettingsData(
    val title: String,
    val route: NavKey,
    val contents: List<Preference>,
    val playerSettings: Boolean = false,
)

private data class SearchResultItem(
    val route: NavKey,
    val title: String,
    val breadcrumbs: String,
    val highlightKey: String,
    val isPlayerSetting: Boolean,
)

private const val MAX_RESULTS = 30
