package eu.kanade.presentation.more.stats

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import eu.kanade.presentation.more.stats.components.StatsContent
import eu.kanade.presentation.more.stats.components.StatsLabels
import eu.kanade.presentation.more.stats.components.StatsNumbers
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun AnimeStatsScreenContent(
    state: StatsScreenState.SuccessAnime,
    paddingValues: PaddingValues,
    onClickTitle: (Long) -> Unit,
) {
    StatsContent(
        numbers = StatsNumbers(
            durationMillis = state.overview.totalSeenDuration,
            titles = state.overview.libraryAnimeCount,
            startedTitles = state.titles.startedAnimeCount,
            completedTitles = state.overview.completedAnimeCount,
            globalUpdateTitles = state.titles.globalUpdateItemCount,
            localTitles = state.titles.localAnimeCount,
            items = state.episodes.totalEpisodeCount,
            finishedItems = state.episodes.readEpisodeCount,
            downloadedItems = state.episodes.downloadCount,
            trackers = state.trackers,
            week = state.week,
            topTitles = state.topTitles,
        ),
        labels = StatsLabels(
            duration = stringResource(AYMR.strings.label_watched_duration),
            items = stringResource(AYMR.strings.episodes),
            finishedItems = stringResource(AYMR.strings.label_watched_episodes),
            week = stringResource(TLMR.strings.stats_episodes_week),
            topTitles = stringResource(TLMR.strings.stats_watched_most),
        ),
        contentPadding = paddingValues,
        onClickTitle = onClickTitle,
    )
}
