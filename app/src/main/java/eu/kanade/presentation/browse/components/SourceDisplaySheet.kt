package eu.kanade.presentation.browse.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.AdaptiveSheet
import eu.kanade.presentation.library.components.LibraryChips
import eu.kanade.presentation.library.components.LibraryModeTile
import eu.kanade.presentation.library.components.LibraryToggleChip
import mihon.app.di.appGraph
import tachiyomi.core.common.preference.Preference
import tachiyomi.domain.library.model.LibraryDisplayMode
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.SliderItem
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

private val displayModes = listOf(
    Triple(MR.strings.action_display_grid, LibraryDisplayMode.CompactGrid, Icons.Outlined.GridOn),
    Triple(MR.strings.action_display_comfortable_grid, LibraryDisplayMode.ComfortableGrid, Icons.Outlined.GridView),
    Triple(MR.strings.action_display_cover_only_grid, LibraryDisplayMode.CoverOnlyGrid, Icons.Outlined.Image),
    Triple(MR.strings.action_display_list, LibraryDisplayMode.List, Icons.AutoMirrored.Outlined.ViewList),
)

/** How the titles of a source are shown, for all sources together. */
@Composable
internal fun SourceDisplaySheet(
    isAnime: Boolean,
    displayMode: LibraryDisplayMode,
    onDisplayModeChange: (LibraryDisplayMode) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val preferences = LocalContext.current.appGraph.sourcePreferences
    val columnsPreference = sourceColumnsPreference()
    val columns = sourceColumns(isAnime)
    val titleSize = sourceTitleSize()

    AdaptiveSheet(onDismissRequest = onDismissRequest) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(top = 12.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(
                modifier = Modifier
                    .height(56.dp)
                    .padding(start = 24.dp, end = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(MR.strings.action_display),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                FilledTonalButton(
                    onClick = {
                        // Back to what the library has
                        columnsPreference.delete()
                        preferences.sourceTitleTextSize.delete()
                    },
                ) {
                    Text(text = stringResource(MR.strings.action_reset))
                }
            }
            Row(
                modifier = Modifier
                    .padding(start = 12.dp, end = 12.dp, bottom = 8.dp)
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                displayModes.forEach { (titleRes, mode, icon) ->
                    LibraryModeTile(
                        label = stringResource(titleRes),
                        icon = icon,
                        isSelected = displayMode == mode,
                        onClick = { onDisplayModeChange(mode) },
                    )
                }
            }
            SliderItem(
                value = columns,
                valueRange = 0..10,
                label = if (displayMode == LibraryDisplayMode.List) {
                    stringResource(AYMR.strings.pref_library_rows)
                } else {
                    stringResource(MR.strings.pref_library_columns)
                },
                valueText = if (columns > 0) columns.toString() else stringResource(MR.strings.label_auto),
                onChange = columnsPreference::set,
                pillColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            )
            if (displayMode != LibraryDisplayMode.CoverOnlyGrid) {
                SliderItem(
                    value = titleSize,
                    valueRange = 10..20,
                    label = stringResource(TLMR.strings.library_title_size),
                    onChange = preferences.sourceTitleTextSize::set,
                    pillColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                )
            }
            LibraryChips {
                LibraryToggleChip(
                    label = stringResource(MR.strings.pref_hide_in_library_items),
                    pref = if (isAnime) preferences.hideInAnimeLibraryItems else preferences.hideInLibraryItems,
                )
            }
        }
    }
}

/** How many titles of a source are next to each other, 0 for as many as fit. It follows the library until it's set. */
@Composable
internal fun sourceColumns(isAnime: Boolean): Int {
    val libraryPreferences = LocalContext.current.appGraph.libraryPreferences
    val own by sourceColumnsPreference().collectAsState()
    val library by when {
        isAnime && isLandscape() -> libraryPreferences.animeLandscapeColumns
        isAnime -> libraryPreferences.animePortraitColumns
        isLandscape() -> libraryPreferences.mangaLandscapeColumns
        else -> libraryPreferences.mangaPortraitColumns
    }.collectAsState()
    return if (own >= 0) own else library
}

internal fun sourceGridCells(columns: Int): GridCells =
    if (columns == 0) GridCells.Adaptive(128.dp) else GridCells.Fixed(columns)

/** The size of the titles of a source, in sp. It follows the library until it's set. */
@Composable
internal fun sourceTitleSize(): Int {
    val appGraph = LocalContext.current.appGraph
    val own by appGraph.sourcePreferences.sourceTitleTextSize.collectAsState()
    val library by appGraph.libraryPreferences.titleTextSize.collectAsState()
    return if (own > 0) own else library
}

@Composable
private fun sourceColumnsPreference(): Preference<Int> {
    val preferences = LocalContext.current.appGraph.sourcePreferences
    return if (isLandscape()) preferences.sourceLandscapeColumns else preferences.sourcePortraitColumns
}

@Composable
private fun isLandscape() = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
