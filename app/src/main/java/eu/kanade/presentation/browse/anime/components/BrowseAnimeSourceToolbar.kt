package eu.kanade.presentation.browse.anime.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.filled.ViewModule
import androidx.compose.material.icons.outlined.Public
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import eu.kanade.presentation.browse.components.SourceDisplaySheet
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.AppBarActions
import eu.kanade.presentation.components.FloatingSearchBar
import eu.kanade.tachiyomi.animesource.AnimeSource
import eu.kanade.tachiyomi.animesource.ConfigurableAnimeSource
import kotlinx.collections.immutable.persistentListOf
import tachiyomi.domain.library.model.LibraryDisplayMode
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.source.local.entries.anime.LocalAnimeSource

/**
 * The actions of a source, floating over its titles.
 *
 * @param searchQuery the button for the search grows into a text field for it, unless it's null.
 * @param onCloseSearch for the arrow in the text field.
 * @param filterButton shown next to them.
 */
@Composable
internal fun BrowseAnimeSourceToolbar(
    searchQuery: String?,
    onSearchQueryChange: (String?) -> Unit,
    onSearch: (String) -> Unit,
    onCloseSearch: () -> Unit,
    source: AnimeSource?,
    displayMode: LibraryDisplayMode,
    onDisplayModeChange: (LibraryDisplayMode) -> Unit,
    onWebViewClick: () -> Unit,
    onHelpClick: () -> Unit,
    onSettingsClick: () -> Unit,
    filterButton: @Composable () -> Unit,
) {
    // Avoid capturing unstable source in actions lambda
    val isLocalSource = source is LocalAnimeSource
    val isConfigurableSource = source is ConfigurableAnimeSource

    var choosingDisplay by remember { mutableStateOf(false) }

    FloatingSearchBar(
        searchQuery = searchQuery,
        onSearchQueryChange = onSearchQueryChange,
        onSearch = onSearch,
        onClose = onCloseSearch,
        sideButton = filterButton,
    ) {
        AppBarActions(
            actions = persistentListOf<AppBar.AppBarAction>().builder()
                .apply {
                    add(
                        AppBar.Action(
                            title = stringResource(MR.strings.action_display_mode),
                            icon = if (displayMode == LibraryDisplayMode.List) {
                                Icons.AutoMirrored.Filled.ViewList
                            } else {
                                Icons.Filled.ViewModule
                            },
                            onClick = { choosingDisplay = true },
                        ),
                    )
                    val pageTitle = stringResource(
                        if (isLocalSource) MR.strings.label_help else MR.strings.action_open_in_web_view,
                    )
                    val onPageClick = if (isLocalSource) onHelpClick else onWebViewClick
                    if (isConfigurableSource) {
                        add(AppBar.OverflowAction(title = pageTitle, onClick = onPageClick))
                        add(
                            AppBar.OverflowAction(
                                title = stringResource(MR.strings.action_settings),
                                onClick = onSettingsClick,
                            ),
                        )
                    } else {
                        // A menu for a single thing would only be one more tap
                        add(
                            AppBar.Action(
                                title = pageTitle,
                                icon = if (isLocalSource) {
                                    Icons.AutoMirrored.Outlined.HelpOutline
                                } else {
                                    Icons.Outlined.Public
                                },
                                onClick = onPageClick,
                            ),
                        )
                    }
                }
                .build(),
        )
    }

    if (choosingDisplay) {
        SourceDisplaySheet(
            isAnime = true,
            displayMode = displayMode,
            onDisplayModeChange = onDisplayModeChange,
            onDismissRequest = { choosingDisplay = false },
        )
    }
}
