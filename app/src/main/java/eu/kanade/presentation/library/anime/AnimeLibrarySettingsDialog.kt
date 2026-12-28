package eu.kanade.presentation.library.anime

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import eu.kanade.presentation.library.components.LibraryChips
import eu.kanade.presentation.library.components.LibraryFilterRow
import eu.kanade.presentation.library.components.LibraryGroupRow
import eu.kanade.presentation.library.components.LibraryModeTile
import eu.kanade.presentation.library.components.LibrarySettingsPage
import eu.kanade.presentation.library.components.LibrarySettingsSheet
import eu.kanade.presentation.library.components.LibrarySortRow
import eu.kanade.presentation.library.components.LibraryToggleChip
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.ui.library.anime.AnimeLibrarySettingsViewModel
import eu.kanade.tachiyomi.util.system.isReleaseBuildType
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.ArrowDownward
import mihon.icons.materialsymbols.rounded.ArrowUpward
import tachiyomi.core.common.preference.TriState
import tachiyomi.domain.category.model.Category
import tachiyomi.domain.library.anime.model.AnimeLibraryGroup
import tachiyomi.domain.library.anime.model.AnimeLibrarySort
import tachiyomi.domain.library.anime.model.sort
import tachiyomi.domain.library.model.LibraryDisplayMode
import tachiyomi.domain.library.service.LibraryPreferences
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.HeadingItem
import tachiyomi.presentation.core.components.SliderItem
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

@Composable
fun AnimeLibrarySettingsDialog(
    onDismissRequest: () -> Unit,
    screenModel: AnimeLibrarySettingsViewModel,
    category: Category?,
    // SY -->
    hasCategories: Boolean,
    // SY <--
) {
    val trackers by screenModel.trackersFlow.collectAsState()
    LibrarySettingsSheet(
        onDismissRequest = onDismissRequest,
        onResetFilters = {
            val preferences = screenModel.libraryPreferences
            val filters = listOf(
                preferences.filterDownloadedAnime,
                preferences.filterUnseen,
                preferences.filterStartedAnime,
                preferences.filterBookmarkedAnime,
                preferences.filterCompletedAnime,
                preferences.filterIntervalCustom,
            ) + trackers.map { preferences.filterTrackedAnime(it.id.toInt()) }
            filters.forEach { it.delete() }
        },
    ) { page ->
        when (page) {
            LibrarySettingsPage.Filter -> FilterPage(screenModel = screenModel)

            LibrarySettingsPage.Sort -> SortPage(category = category, screenModel = screenModel)

            LibrarySettingsPage.Display -> DisplayPage(screenModel = screenModel)

            // SY -->
            LibrarySettingsPage.Group -> GroupPage(screenModel = screenModel, hasCategories = hasCategories)
            // SY <--
        }
    }
}

@Composable
private fun FilterPage(
    screenModel: AnimeLibrarySettingsViewModel,
) {
    val filterDownloaded by screenModel.libraryPreferences.filterDownloadedAnime.collectAsState()
    val downloadedOnly by screenModel.preferences.downloadedOnly.collectAsState()
    val autoUpdateAnimeRestrictions by screenModel.libraryPreferences.autoUpdateMangaRestrictions.collectAsState()

    LibraryFilterRow(
        label = stringResource(MR.strings.label_downloaded),
        icon = Icons.Outlined.Download,
        state = if (downloadedOnly) {
            TriState.ENABLED_IS
        } else {
            filterDownloaded
        },
        enabled = !downloadedOnly,
        onClick = { screenModel.toggleFilter(LibraryPreferences::filterDownloadedAnime) },
    )
    val filterUnseen by screenModel.libraryPreferences.filterUnseen.collectAsState()
    LibraryFilterRow(
        label = stringResource(AYMR.strings.action_filter_unseen),
        icon = Icons.Outlined.VisibilityOff,
        state = filterUnseen,
        onClick = { screenModel.toggleFilter(LibraryPreferences::filterUnseen) },
    )
    val filterStarted by screenModel.libraryPreferences.filterStartedAnime.collectAsState()
    LibraryFilterRow(
        label = stringResource(MR.strings.label_started),
        icon = Icons.Outlined.PlayCircle,
        state = filterStarted,
        onClick = { screenModel.toggleFilter(LibraryPreferences::filterStartedAnime) },
    )
    val filterBookmarked by screenModel.libraryPreferences.filterBookmarkedAnime.collectAsState()
    LibraryFilterRow(
        label = stringResource(MR.strings.action_filter_bookmarked),
        icon = Icons.Outlined.Bookmarks,
        state = filterBookmarked,
        onClick = { screenModel.toggleFilter(LibraryPreferences::filterBookmarkedAnime) },
    )
    val filterCompleted by screenModel.libraryPreferences.filterCompletedAnime.collectAsState()
    LibraryFilterRow(
        label = stringResource(MR.strings.completed),
        icon = Icons.Outlined.CheckCircle,
        state = filterCompleted,
        onClick = { screenModel.toggleFilter(LibraryPreferences::filterCompletedAnime) },
    )
    // TODO: re-enable when custom intervals are ready for stable
    if ((!isReleaseBuildType) && LibraryPreferences.ENTRY_OUTSIDE_RELEASE_PERIOD in autoUpdateAnimeRestrictions) {
        val filterIntervalCustom by screenModel.libraryPreferences.filterIntervalCustom.collectAsState()
        LibraryFilterRow(
            label = stringResource(MR.strings.action_filter_interval_custom),
            icon = Icons.Outlined.Schedule,
            state = filterIntervalCustom,
            onClick = { screenModel.toggleFilter { it.filterIntervalCustom } },
        )
    }

    val trackers by screenModel.trackersFlow.collectAsState()
    when (trackers.size) {
        0 -> {
            // No trackers
        }

        1 -> {
            val service = trackers[0]
            val filterTracker by screenModel.libraryPreferences.filterTrackedAnime(
                service.id.toInt(),
            ).collectAsState()
            LibraryFilterRow(
                label = stringResource(MR.strings.action_filter_tracked),
                icon = Icons.Outlined.Sync,
                state = filterTracker,
                onClick = { screenModel.toggleTracker(service.id.toInt()) },
            )
        }

        else -> {
            HeadingItem(MR.strings.action_filter_tracked)
            trackers.map { service ->
                val filterTracker by screenModel.libraryPreferences.filterTrackedAnime(
                    service.id.toInt(),
                ).collectAsState()
                LibraryFilterRow(
                    label = service.name,
                    icon = Icons.Outlined.Sync,
                    state = filterTracker,
                    onClick = { screenModel.toggleTracker(service.id.toInt()) },
                )
            }
        }
    }
}

@Composable
private fun SortPage(
    category: Category?,
    screenModel: AnimeLibrarySettingsViewModel,
) {
    val trackers by screenModel.trackersFlow.collectAsState()
    // SY -->
    val globalSortMode by screenModel.libraryPreferences.animeSortingMode.collectAsState()
    val sortingMode = if (screenModel.grouping == AnimeLibraryGroup.BY_DEFAULT) {
        category.sort.type
    } else {
        globalSortMode.type
    }
    val sortDescending = if (screenModel.grouping == AnimeLibraryGroup.BY_DEFAULT) {
        category.sort.isAscending
    } else {
        globalSortMode.isAscending
    }.not()
    // SY <--
    val directionIcon = if (sortDescending) {
        MaterialSymbols.Rounded.ArrowDownward
    } else {
        MaterialSymbols.Rounded.ArrowUpward
    }

    val options = remember(trackers.isEmpty()) {
        val trackerMeanPair = if (trackers.isNotEmpty()) {
            MR.strings.action_sort_tracker_score to AnimeLibrarySort.Type.TrackerMean
        } else {
            null
        }
        listOfNotNull(
            MR.strings.action_sort_alpha to AnimeLibrarySort.Type.Alphabetical,
            AYMR.strings.action_sort_total_episodes to AnimeLibrarySort.Type.TotalEpisodes,
            AYMR.strings.action_sort_last_seen to AnimeLibrarySort.Type.LastSeen,
            AYMR.strings.action_sort_last_anime_update to AnimeLibrarySort.Type.LastUpdate,
            AYMR.strings.action_sort_unseen_count to AnimeLibrarySort.Type.UnseenCount,
            AYMR.strings.action_sort_latest_episode to AnimeLibrarySort.Type.LatestEpisode,
            AYMR.strings.action_sort_episode_fetch_date to AnimeLibrarySort.Type.EpisodeFetchDate,
            MR.strings.action_sort_date_added to AnimeLibrarySort.Type.DateAdded,
            trackerMeanPair,
            AYMR.strings.action_sort_airing_time to AnimeLibrarySort.Type.AiringTime,
            MR.strings.action_sort_random to AnimeLibrarySort.Type.Random,
        )
    }

    options.map { (titleRes, mode) ->
        if (mode == AnimeLibrarySort.Type.Random) {
            LibrarySortRow(
                label = stringResource(titleRes),
                icon = Icons.Default.Refresh
                    .takeIf { sortingMode == AnimeLibrarySort.Type.Random },
                onClick = {
                    screenModel.setSort(category, mode, AnimeLibrarySort.Direction.Ascending)
                },
            )
            return@map
        }
        LibrarySortRow(
            label = stringResource(titleRes),
            icon = directionIcon.takeIf { sortingMode == mode },
            onClick = {
                val isTogglingDirection = sortingMode == mode
                val direction = when {
                    isTogglingDirection -> if (sortDescending) {
                        AnimeLibrarySort.Direction.Ascending
                    } else {
                        AnimeLibrarySort.Direction.Descending
                    }

                    else -> if (sortDescending) {
                        AnimeLibrarySort.Direction.Descending
                    } else {
                        AnimeLibrarySort.Direction.Ascending
                    }
                }
                screenModel.setSort(category, mode, direction)
            },
        )
    }
}

private val displayModes = listOf(
    Triple(MR.strings.action_display_grid, LibraryDisplayMode.CompactGrid, Icons.Outlined.GridOn),
    Triple(MR.strings.action_display_comfortable_grid, LibraryDisplayMode.ComfortableGrid, Icons.Outlined.GridView),
    Triple(MR.strings.action_display_cover_only_grid, LibraryDisplayMode.CoverOnlyGrid, Icons.Outlined.Image),
    Triple(MR.strings.action_display_list, LibraryDisplayMode.List, Icons.AutoMirrored.Outlined.ViewList),
)

@Composable
private fun DisplayPage(
    screenModel: AnimeLibrarySettingsViewModel,
) {
    val displayMode by screenModel.libraryPreferences.displayMode.collectAsState()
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
                onClick = { screenModel.setDisplayMode(mode) },
            )
        }
    }

    val configuration = LocalConfiguration.current
    val columnPreference = remember {
        if (configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) {
            screenModel.libraryPreferences.animeLandscapeColumns
        } else {
            screenModel.libraryPreferences.animePortraitColumns
        }
    }

    val columns by columnPreference.collectAsState()
    if (displayMode == LibraryDisplayMode.List) {
        SliderItem(
            value = columns,
            valueRange = 0..10,
            label = stringResource(AYMR.strings.pref_library_rows),
            valueText = if (columns > 0) {
                columns.toString()
            } else {
                stringResource(MR.strings.label_auto)
            },
            onChange = columnPreference::set,
            pillColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        )
    } else {
        SliderItem(
            value = columns,
            valueRange = 0..10,
            label = stringResource(MR.strings.pref_library_columns),
            valueText = if (columns > 0) {
                columns.toString()
            } else {
                stringResource(MR.strings.label_auto)
            },
            onChange = columnPreference::set,
            pillColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        )
    }

    if (displayMode != LibraryDisplayMode.CoverOnlyGrid) {
        val titleSizePreference = screenModel.libraryPreferences.titleTextSize
        val titleSize by titleSizePreference.collectAsState()
        SliderItem(
            value = titleSize,
            valueRange = 10..20,
            label = stringResource(TLMR.strings.library_title_size),
            onChange = titleSizePreference::set,
            pillColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        )
    }

    HeadingItem(MR.strings.overlay_header)
    LibraryChips {
        LibraryToggleChip(
            label = stringResource(AYMR.strings.action_display_download_badge_anime),
            pref = screenModel.libraryPreferences.downloadBadge,
        )
        LibraryToggleChip(
            label = stringResource(AYMR.strings.action_display_unseen_badge),
            pref = screenModel.libraryPreferences.unreadBadge,
        )
        LibraryToggleChip(
            label = stringResource(MR.strings.action_display_local_badge),
            pref = screenModel.libraryPreferences.localBadge,
        )
        LibraryToggleChip(
            label = stringResource(MR.strings.action_display_language_badge),
            pref = screenModel.libraryPreferences.languageBadge,
        )
        LibraryToggleChip(
            label = stringResource(AYMR.strings.action_display_show_continue_reading_button),
            pref = screenModel.libraryPreferences.showContinueReadingButton,
        )
    }

    HeadingItem(MR.strings.tabs_header)
    LibraryChips {
        LibraryToggleChip(
            label = stringResource(MR.strings.action_display_show_tabs),
            pref = screenModel.libraryPreferences.categoryTabs,
        )
        LibraryToggleChip(
            label = stringResource(MR.strings.action_display_show_number_of_items),
            pref = screenModel.libraryPreferences.categoryNumberOfItems,
        )
    }
}

data class GroupMode(
    val int: Int,
    val nameRes: Int,
    val drawableRes: Int,
)

private fun groupTypeDrawableRes(type: Int): Int {
    return when (type) {
        AnimeLibraryGroup.BY_STATUS -> R.drawable.ic_progress_clock_24dp
        AnimeLibraryGroup.BY_TRACK_STATUS -> R.drawable.ic_sync_24dp
        AnimeLibraryGroup.BY_SOURCE -> R.drawable.ic_browse_filled_24dp
        AnimeLibraryGroup.BY_TAG -> R.drawable.ic_tag_24dp
        AnimeLibraryGroup.UNGROUPED -> R.drawable.ic_ungroup_24dp
        else -> R.drawable.ic_label_24dp
    }
}

@Composable
private fun GroupPage(
    screenModel: AnimeLibrarySettingsViewModel,
    hasCategories: Boolean,
) {
    val trackers by screenModel.trackersFlow.collectAsState()

    val groups = remember(hasCategories, trackers) {
        buildList {
            add(AnimeLibraryGroup.BY_DEFAULT)
            add(AnimeLibraryGroup.BY_SOURCE)
            add(AnimeLibraryGroup.BY_TAG)
            add(AnimeLibraryGroup.BY_STATUS)
            if (trackers.isNotEmpty()) {
                add(AnimeLibraryGroup.BY_TRACK_STATUS)
            }
            if (hasCategories) {
                add(AnimeLibraryGroup.UNGROUPED)
            }
        }.map {
            GroupMode(
                it,
                AnimeLibraryGroup.groupTypeStringRes(it, hasCategories),
                groupTypeDrawableRes(it),
            )
        }
    }

    groups.fastForEach {
        LibraryGroupRow(
            label = stringResource(it.nameRes),
            icon = painterResource(it.drawableRes),
            isSelected = it.int == screenModel.grouping,
            onClick = {
                screenModel.setGrouping(it.int)
            },
        )
    }
}
