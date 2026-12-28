package eu.kanade.presentation.more.stats

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import eu.kanade.presentation.more.stats.components.StatsContent
import eu.kanade.presentation.more.stats.components.StatsLabels
import eu.kanade.presentation.more.stats.components.StatsNumbers
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun MangaStatsScreenContent(
    state: StatsScreenState.SuccessManga,
    paddingValues: PaddingValues,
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
        ),
        labels = StatsLabels(
            duration = stringResource(MR.strings.label_read_duration),
            items = stringResource(MR.strings.chapters),
            finishedItems = stringResource(MR.strings.label_read_chapters),
        ),
        contentPadding = paddingValues,
    )
}
