package eu.kanade.presentation.library.manga

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Image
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
import eu.kanade.tachiyomi.ui.library.manga.MangaLibrarySettingsViewModel
import eu.kanade.tachiyomi.util.system.isReleaseBuildType
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.ArrowDownward
import mihon.icons.materialsymbols.rounded.ArrowUpward
import mihon.icons.materialsymbols.rounded.Refresh
import tachiyomi.core.common.preference.TriState
import tachiyomi.domain.category.model.Category
import tachiyomi.domain.library.manga.model.MangaLibraryGroup
import tachiyomi.domain.library.manga.model.MangaLibrarySort
import tachiyomi.domain.library.manga.model.sort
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
fun MangaLibrarySettingsDialog(
    onDismissRequest: () -> Unit,
    viewModel: MangaLibrarySettingsViewModel,
    category: Category?,
    // SY -->
    hasCategories: Boolean,
    // SY <--
) {
    val trackers by viewModel.trackersFlow.collectAsState()
    LibrarySettingsSheet(
        onDismissRequest = onDismissRequest,
        onResetFilters = {
            val preferences = viewModel.libraryPreferences
            val filters = listOf(
                preferences.filterDownloadedManga,
                preferences.filterUnread,
                preferences.filterStarted,
                preferences.filterBookmarked,
                preferences.filterCompleted,
                preferences.filterIntervalCustom,
            ) + trackers.map { preferences.filterTrackedManga(it.id.toInt()) }
            filters.forEach { it.delete() }
        },
    ) { page ->
        when (page) {
            LibrarySettingsPage.Filter -> FilterPage(viewModel = viewModel)

            LibrarySettingsPage.Sort -> SortPage(category = category, viewModel = viewModel)

            LibrarySettingsPage.Display -> DisplayPage(viewModel = viewModel)

            // SY -->
            LibrarySettingsPage.Group -> GroupPage(viewModel = viewModel, hasCategories = hasCategories)
            // SY <--
        }
    }
}

@Composable
private fun FilterPage(
    viewModel: MangaLibrarySettingsViewModel,
) {
    val filterDownloaded by viewModel.libraryPreferences.filterDownloadedManga.collectAsState()
    val downloadedOnly by viewModel.preferences.downloadedOnly.collectAsState()
    val autoUpdateMangaRestrictions by viewModel.libraryPreferences.autoUpdateMangaRestrictions.collectAsState()

    LibraryFilterRow(
        label = stringResource(MR.strings.label_downloaded),
        icon = Icons.Outlined.Download,
        state = if (downloadedOnly) {
            TriState.ENABLED_IS
        } else {
            filterDownloaded
        },
        enabled = !downloadedOnly,
        onClick = { viewModel.toggleFilter(LibraryPreferences::filterDownloadedManga) },
    )
    val filterUnread by viewModel.libraryPreferences.filterUnread.collectAsState()
    LibraryFilterRow(
        label = stringResource(MR.strings.action_filter_unread),
        icon = Icons.Outlined.VisibilityOff,
        state = filterUnread,
        onClick = { viewModel.toggleFilter { it.filterUnread } },
    )
    val filterStarted by viewModel.libraryPreferences.filterStarted.collectAsState()
    LibraryFilterRow(
        label = stringResource(MR.strings.label_started),
        icon = Icons.AutoMirrored.Outlined.MenuBook,
        state = filterStarted,
        onClick = { viewModel.toggleFilter(LibraryPreferences::filterStarted) },
    )
    val filterBookmarked by viewModel.libraryPreferences.filterBookmarked.collectAsState()
    LibraryFilterRow(
        label = stringResource(MR.strings.action_filter_bookmarked),
        icon = Icons.Outlined.Bookmarks,
        state = filterBookmarked,
        onClick = { viewModel.toggleFilter(LibraryPreferences::filterBookmarked) },
    )
    val filterCompleted by viewModel.libraryPreferences.filterCompleted.collectAsState()
    LibraryFilterRow(
        label = stringResource(MR.strings.completed),
        icon = Icons.Outlined.CheckCircle,
        state = filterCompleted,
        onClick = { viewModel.toggleFilter(LibraryPreferences::filterCompleted) },
    )

    // TODO: re-enable when custom intervals are ready for stable
    if ((!isReleaseBuildType) && LibraryPreferences.ENTRY_OUTSIDE_RELEASE_PERIOD in autoUpdateMangaRestrictions) {
        val filterIntervalCustom by viewModel.libraryPreferences.filterIntervalCustom.collectAsState()
        LibraryFilterRow(
            label = stringResource(MR.strings.action_filter_interval_custom),
            icon = Icons.Outlined.Schedule,
            state = filterIntervalCustom,
            onClick = { viewModel.toggleFilter { it.filterIntervalCustom } },
        )
    }

    val trackers by viewModel.trackersFlow.collectAsState()
    when (trackers.size) {
        0 -> {
            // No trackers
        }

        1 -> {
            val service = trackers[0]
            val filterTracker by viewModel.libraryPreferences.filterTrackedManga(
                service.id.toInt(),
            ).collectAsState()
            LibraryFilterRow(
                label = stringResource(MR.strings.action_filter_tracked),
                icon = Icons.Outlined.Sync,
                state = filterTracker,
                onClick = { viewModel.toggleTracker(service.id.toInt()) },
            )
        }

        else -> {
            HeadingItem(MR.strings.action_filter_tracked)
            trackers.map { service ->
                val filterTracker by viewModel.libraryPreferences.filterTrackedManga(
                    service.id.toInt(),
                ).collectAsState()
                LibraryFilterRow(
                    label = service.name,
                    icon = Icons.Outlined.Sync,
                    state = filterTracker,
                    onClick = { viewModel.toggleTracker(service.id.toInt()) },
                )
            }
        }
    }
}

@Composable
private fun SortPage(
    category: Category?,
    viewModel: MangaLibrarySettingsViewModel,
) {
    val trackers by viewModel.trackersFlow.collectAsState()
    // SY -->
    val globalSortMode by viewModel.libraryPreferences.mangaSortingMode.collectAsState()
    val sortingMode = if (viewModel.grouping == MangaLibraryGroup.BY_DEFAULT) {
        category.sort.type
    } else {
        globalSortMode.type
    }
    val sortDescending = if (viewModel.grouping == MangaLibraryGroup.BY_DEFAULT) {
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
            MR.strings.action_sort_tracker_score to MangaLibrarySort.Type.TrackerMean
        } else {
            null
        }
        listOfNotNull(
            MR.strings.action_sort_alpha to MangaLibrarySort.Type.Alphabetical,
            MR.strings.action_sort_total to MangaLibrarySort.Type.TotalChapters,
            MR.strings.action_sort_last_read to MangaLibrarySort.Type.LastRead,
            AYMR.strings.action_sort_last_manga_update to MangaLibrarySort.Type.LastUpdate,
            MR.strings.action_sort_unread_count to MangaLibrarySort.Type.UnreadCount,
            MR.strings.action_sort_latest_chapter to MangaLibrarySort.Type.LatestChapter,
            MR.strings.action_sort_chapter_fetch_date to MangaLibrarySort.Type.ChapterFetchDate,
            MR.strings.action_sort_date_added to MangaLibrarySort.Type.DateAdded,
            trackerMeanPair,
            MR.strings.action_sort_random to MangaLibrarySort.Type.Random,
        )
    }

    options.map { (titleRes, mode) ->
        if (mode == MangaLibrarySort.Type.Random) {
            LibrarySortRow(
                label = stringResource(titleRes),
                icon = MaterialSymbols.Rounded.Refresh
                    .takeIf { sortingMode == MangaLibrarySort.Type.Random },
                onClick = {
                    viewModel.setSort(category, mode, MangaLibrarySort.Direction.Ascending)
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
                        MangaLibrarySort.Direction.Ascending
                    } else {
                        MangaLibrarySort.Direction.Descending
                    }

                    else -> if (sortDescending) {
                        MangaLibrarySort.Direction.Descending
                    } else {
                        MangaLibrarySort.Direction.Ascending
                    }
                }
                viewModel.setSort(category, mode, direction)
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
    viewModel: MangaLibrarySettingsViewModel,
) {
    val displayMode by viewModel.libraryPreferences.displayMode.collectAsState()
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
                onClick = { viewModel.setDisplayMode(mode) },
            )
        }
    }

    val configuration = LocalConfiguration.current
    val columnPreference = remember {
        if (configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) {
            viewModel.libraryPreferences.mangaLandscapeColumns
        } else {
            viewModel.libraryPreferences.mangaPortraitColumns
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
        val titleSizePreference = viewModel.libraryPreferences.titleTextSize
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
            label = stringResource(MR.strings.action_display_download_badge),
            pref = viewModel.libraryPreferences.downloadBadge,
        )
        LibraryToggleChip(
            label = stringResource(MR.strings.action_display_unread_badge),
            pref = viewModel.libraryPreferences.unreadBadge,
        )
        LibraryToggleChip(
            label = stringResource(MR.strings.action_display_local_badge),
            pref = viewModel.libraryPreferences.localBadge,
        )
        LibraryToggleChip(
            label = stringResource(MR.strings.action_display_language_badge),
            pref = viewModel.libraryPreferences.languageBadge,
        )
        LibraryToggleChip(
            label = stringResource(AYMR.strings.action_display_show_continue_reading_button),
            pref = viewModel.libraryPreferences.showContinueReadingButton,
        )
    }

    HeadingItem(MR.strings.tabs_header)
    LibraryChips {
        LibraryToggleChip(
            label = stringResource(MR.strings.action_display_show_tabs),
            pref = viewModel.libraryPreferences.categoryTabs,
        )
        LibraryToggleChip(
            label = stringResource(MR.strings.action_display_show_number_of_items),
            pref = viewModel.libraryPreferences.categoryNumberOfItems,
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
        MangaLibraryGroup.BY_STATUS -> R.drawable.ic_progress_clock_24dp
        MangaLibraryGroup.BY_TRACK_STATUS -> R.drawable.ic_sync_24dp
        MangaLibraryGroup.BY_SOURCE -> R.drawable.ic_browse_filled_24dp
        MangaLibraryGroup.BY_TAG -> R.drawable.ic_tag_24dp
        MangaLibraryGroup.UNGROUPED -> R.drawable.ic_ungroup_24dp
        else -> R.drawable.ic_label_24dp
    }
}

@Composable
private fun GroupPage(
    viewModel: MangaLibrarySettingsViewModel,
    hasCategories: Boolean,
) {
    val trackers by viewModel.trackersFlow.collectAsState()

    val groups = remember(hasCategories, trackers) {
        buildList {
            add(MangaLibraryGroup.BY_DEFAULT)
            add(MangaLibraryGroup.BY_SOURCE)
            add(MangaLibraryGroup.BY_TAG)
            add(MangaLibraryGroup.BY_STATUS)
            if (trackers.isNotEmpty()) {
                add(MangaLibraryGroup.BY_TRACK_STATUS)
            }
            if (hasCategories) {
                add(MangaLibraryGroup.UNGROUPED)
            }
        }.map {
            GroupMode(
                it,
                MangaLibraryGroup.groupTypeStringRes(it, hasCategories),
                groupTypeDrawableRes(it),
            )
        }
    }

    groups.fastForEach {
        LibraryGroupRow(
            label = stringResource(it.nameRes),
            icon = painterResource(it.drawableRes),
            isSelected = it.int == viewModel.grouping,
            onClick = {
                viewModel.setGrouping(it.int)
            },
        )
    }
}
