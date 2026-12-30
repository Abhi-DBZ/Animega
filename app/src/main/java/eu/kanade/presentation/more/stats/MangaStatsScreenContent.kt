package eu.kanade.presentation.more.stats

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import eu.kanade.presentation.more.stats.components.StatsContent
import eu.kanade.presentation.more.stats.components.StatsLabels
import eu.kanade.presentation.more.stats.components.StatsNumbers
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun MangaStatsScreenContent(
    state: StatsScreenState.SuccessManga,
    paddingValues: PaddingValues,
    onClickTitle: (Long) -> Unit,
) {
    StatsContent(
        numbers = StatsNumbers(
            durationMillis = state.overview.totalReadDuration,
            titles = state.overview.libraryMangaCount,
            startedTitles = state.titles.startedMangaCount,
            completedTitles = state.overview.completedMangaCount,
            globalUpdateTitles = state.titles.globalUpdateItemCount,
            localTitles = state.titles.localMangaCount,
            items = state.chapters.totalChapterCount,
            finishedItems = state.chapters.readChapterCount,
            downloadedItems = state.chapters.downloadCount,
            trackers = state.trackers,
            week = state.week,
            topTitles = state.topTitles,
        ),
        labels = StatsLabels(
            duration = stringResource(MR.strings.label_read_duration),
            items = stringResource(MR.strings.chapters),
            finishedItems = stringResource(MR.strings.label_read_chapters),
            week = stringResource(TLMR.strings.stats_chapters_week),
            topTitles = stringResource(TLMR.strings.stats_read_most),
        ),
        contentPadding = paddingValues,
        onClickTitle = onClickTitle,
    )
}
