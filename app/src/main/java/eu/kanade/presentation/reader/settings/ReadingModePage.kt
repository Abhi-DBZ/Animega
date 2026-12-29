package eu.kanade.presentation.reader.settings

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import eu.kanade.domain.entries.manga.model.readerOrientation
import eu.kanade.domain.entries.manga.model.readingMode
import eu.kanade.presentation.browse.components.CheckFilterChip
import eu.kanade.presentation.components.SwitchRows
import eu.kanade.tachiyomi.ui.reader.setting.ReaderOrientation
import eu.kanade.tachiyomi.ui.reader.setting.ReaderPreferences
import eu.kanade.tachiyomi.ui.reader.setting.ReaderSettingsViewModel
import eu.kanade.tachiyomi.ui.reader.setting.ReadingMode
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.HeadingItem
import tachiyomi.presentation.core.components.SettingsChipRow
import tachiyomi.presentation.core.components.SliderItem
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState
import java.text.NumberFormat

@Composable
internal fun ColumnScope.ReadingModePage(viewModel: ReaderSettingsViewModel) {
    HeadingItem(MR.strings.pref_category_for_this_series)
    val manga by viewModel.mangaFlow.collectAsState()
    val readingMode = remember(manga) { ReadingMode.fromPreference(manga?.readingMode?.toInt()) }
    SettingsChipRow(MR.strings.pref_category_reading_mode) {
        ReadingMode.entries.map {
            CheckFilterChip(
                label = stringResource(it.stringRes),
                checked = it == readingMode,
                onClick = { viewModel.setReadingMode(it) },
            )
        }
    }

    val orientation = remember(manga) { ReaderOrientation.fromPreference(manga?.readerOrientation?.toInt()) }
    SettingsChipRow(MR.strings.rotation_type) {
        ReaderOrientation.entries.map {
            CheckFilterChip(
                label = stringResource(it.stringRes),
                checked = it == orientation,
                onClick = { viewModel.setOrientation(it) },
            )
        }
    }

    val resolvedReadingMode by viewModel.readingMode.collectAsState()
    if (resolvedReadingMode.type is ReadingMode.ViewerType.Webtoon) {
        WebtoonViewerSettings(viewModel, resolvedReadingMode)
    } else {
        PagerViewerSettings(viewModel, resolvedReadingMode)
    }
}

@Composable
private fun ColumnScope.PagerViewerSettings(viewModel: ReaderSettingsViewModel, readingMode: ReadingMode) {
    HeadingItem(MR.strings.pager_viewer)

    val navigationModePager by viewModel.preferences.navigationModePager.collectAsState()
    val pagerNavInverted by viewModel.preferences.pagerNavInverted.collectAsState()
    TapZonesItems(
        readingMode = readingMode,
        selected = navigationModePager,
        onSelect = viewModel.preferences.navigationModePager::set,
        invertMode = pagerNavInverted,
        onSelectInvertMode = viewModel.preferences.pagerNavInverted::set,
    )

    val imageScaleType by viewModel.preferences.imageScaleType.collectAsState()
    SettingsChipRow(MR.strings.pref_image_scale_type) {
        ReaderPreferences.ImageScaleType.mapIndexed { index, it ->
            CheckFilterChip(
                label = stringResource(it),
                checked = imageScaleType == index + 1,
                onClick = { viewModel.preferences.imageScaleType.set(index + 1) },
            )
        }
    }

    val zoomStart by viewModel.preferences.zoomStart.collectAsState()
    SettingsChipRow(MR.strings.pref_zoom_start) {
        ReaderPreferences.ZoomStart.mapIndexed { index, it ->
            CheckFilterChip(
                label = stringResource(it),
                checked = zoomStart == index + 1,
                onClick = { viewModel.preferences.zoomStart.set(index + 1) },
            )
        }
    }

    // SY -->
    val pageLayout by viewModel.preferences.pageLayout.collectAsState()
    SettingsChipRow(TLMR.strings.page_layout) {
        ReaderPreferences.PageLayouts.mapIndexed { index, text ->
            CheckFilterChip(
                label = stringResource(text),
                checked = pageLayout == index,
                onClick = { viewModel.preferences.pageLayout.set(index) },
            )
        }
    }
    // SY <--

    val dualPageSplitPaged by viewModel.preferences.dualPageSplitPaged.collectAsState()
    val dualPageRotateToFit by viewModel.preferences.dualPageRotateToFit.collectAsState()
    SwitchRows(
        buildList {
            add(MR.strings.pref_crop_borders to viewModel.preferences.cropBorders)
            add(MR.strings.pref_landscape_zoom to viewModel.preferences.landscapeZoom)
            add(MR.strings.pref_navigate_pan to viewModel.preferences.navigateToPan)
            add(MR.strings.pref_dual_page_split to viewModel.preferences.dualPageSplitPaged)
            if (dualPageSplitPaged) {
                add(MR.strings.pref_dual_page_invert to viewModel.preferences.dualPageInvertPaged)
            }
            add(MR.strings.pref_page_rotate to viewModel.preferences.dualPageRotateToFit)
            if (dualPageRotateToFit) {
                add(MR.strings.pref_page_rotate_invert to viewModel.preferences.dualPageRotateToFitInvert)
            }
            // SY -->
            add(MR.strings.pref_page_transitions to viewModel.preferences.pageTransitionsPager)
            add(TLMR.strings.invert_double_pages to viewModel.preferences.invertDoublePages)
            // SY <--
        },
    )

    // SY -->
    val centerMarginType by viewModel.preferences.centerMarginType.collectAsState()
    SettingsChipRow(TLMR.strings.pref_center_margin) {
        ReaderPreferences.CenterMarginTypes.mapIndexed { index, text ->
            CheckFilterChip(
                label = stringResource(text),
                checked = centerMarginType == index,
                onClick = { viewModel.preferences.centerMarginType.set(index) },
            )
        }
    }
    // SY <--
}

@Composable
private fun ColumnScope.WebtoonViewerSettings(viewModel: ReaderSettingsViewModel, readingMode: ReadingMode) {
    val numberFormat = remember { NumberFormat.getPercentInstance() }

    HeadingItem(MR.strings.webtoon_viewer)

    val navigationModeWebtoon by viewModel.preferences.navigationModeWebtoon.collectAsState()
    val webtoonNavInverted by viewModel.preferences.webtoonNavInverted.collectAsState()
    TapZonesItems(
        readingMode = readingMode,
        selected = navigationModeWebtoon,
        onSelect = viewModel.preferences.navigationModeWebtoon::set,
        invertMode = webtoonNavInverted,
        onSelectInvertMode = viewModel.preferences.webtoonNavInverted::set,
    )

    val webtoonSidePadding by viewModel.preferences.webtoonSidePadding.collectAsState()
    SliderItem(
        value = webtoonSidePadding,
        valueRange = ReaderPreferences.let { it.WEBTOON_PADDING_MIN..it.WEBTOON_PADDING_MAX },
        label = stringResource(MR.strings.pref_webtoon_side_padding),
        valueText = numberFormat.format(webtoonSidePadding / 100f),
        onChange = {
            viewModel.preferences.webtoonSidePadding.set(it)
        },
        pillColor = MaterialTheme.colorScheme.surfaceContainerHighest,
    )

    val dualPageSplitWebtoon by viewModel.preferences.dualPageSplitWebtoon.collectAsState()
    val dualPageRotateToFitWebtoon by viewModel.preferences.dualPageRotateToFitWebtoon.collectAsState()
    SwitchRows(
        buildList {
            add(MR.strings.pref_crop_borders to viewModel.preferences.cropBordersWebtoon)
            add(MR.strings.pref_dual_page_split to viewModel.preferences.dualPageSplitWebtoon)
            if (dualPageSplitWebtoon) {
                add(MR.strings.pref_dual_page_invert to viewModel.preferences.dualPageInvertWebtoon)
            }
            add(MR.strings.pref_page_rotate to viewModel.preferences.dualPageRotateToFitWebtoon)
            if (dualPageRotateToFitWebtoon) {
                add(MR.strings.pref_page_rotate_invert to viewModel.preferences.dualPageRotateToFitInvertWebtoon)
            }
            add(MR.strings.pref_double_tap_zoom to viewModel.preferences.webtoonDoubleTapZoomEnabled)
            add(MR.strings.pref_webtoon_disable_zoom_out to viewModel.preferences.webtoonDisableZoomOut)
        },
    )
}
