package eu.kanade.presentation.track.anime

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.theme.TachiyomiPreviewTheme
import eu.kanade.presentation.track.components.EmptyTrackCard
import eu.kanade.presentation.track.components.TrackCard
import eu.kanade.presentation.track.components.TrackDetails
import eu.kanade.tachiyomi.data.track.AnimeTracker
import eu.kanade.tachiyomi.ui.entries.anime.track.AnimeTrackItem
import eu.kanade.tachiyomi.util.lang.toJavaLocalDate
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import java.time.format.DateTimeFormatter

@Composable
fun AnimeTrackInfoDialogHome(
    trackItems: List<AnimeTrackItem>?,
    dateFormat: DateTimeFormatter,
    // AM -->
    isSeason: Boolean = false,
    // <-- AM
    onStatusClick: (AnimeTrackItem) -> Unit,
    onEpisodeClick: (AnimeTrackItem) -> Unit,
    onEpisodeChange: (AnimeTrackItem, Int) -> Unit,
    onScoreClick: (AnimeTrackItem) -> Unit,
    onStartDateEdit: (AnimeTrackItem) -> Unit,
    onEndDateEdit: (AnimeTrackItem) -> Unit,
    onNewSearch: (AnimeTrackItem) -> Unit,
    onOpenInBrowser: (AnimeTrackItem) -> Unit,
    onRemoved: (AnimeTrackItem) -> Unit,
    onCopyLink: (AnimeTrackItem) -> Unit,
    onTogglePrivate: (AnimeTrackItem) -> Unit,
) {
    Column(
        modifier = Modifier
            .animateContentSize()
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .windowInsetsPadding(WindowInsets.systemBars),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        when {
            trackItems == null -> CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
            trackItems.isEmpty() -> Text(text = stringResource(TLMR.strings.track_no_services_available))
        }
        trackItems?.forEach { item ->
            if (item.track != null) {
                val supportsScoring = item.tracker.animeService.getScoreList().isNotEmpty()
                val supportsReadingDates = item.tracker.supportsReadingDates
                val supportsPrivate = item.tracker.supportsPrivateTracking
                val status = (item.tracker as? AnimeTracker)?.getStatusForAnime(item.track.status)
                val details = TrackDetails(
                    status = status?.let { stringResource(it) }.orEmpty(),
                    onStatusClick = { onStatusClick(item) },
                    progressLabel = stringResource(AYMR.strings.label_watched_episodes),
                    progress = item.track.lastEpisodeSeen.toInt(),
                    total = item.track.totalEpisodes,
                    onProgressClick = { onEpisodeClick(item) },
                    onProgressChange = { onEpisodeChange(item, it) },
                    score = item.tracker.animeService.displayScore(item.track)
                        .takeIf { supportsScoring && item.track.score != 0.0 },
                    onScoreClick = { onScoreClick(item) }
                        .takeIf { supportsScoring },
                    startDate = dateFormat.format(item.track.startDate.toJavaLocalDate())
                        .takeIf { supportsReadingDates && item.track.startDate != 0L },
                    onStartDateClick = { onStartDateEdit(item) }
                        .takeIf { supportsReadingDates },
                    endDate = dateFormat.format(item.track.finishDate.toJavaLocalDate())
                        .takeIf { supportsReadingDates && item.track.finishDate != 0L },
                    onEndDateClick = { onEndDateEdit(item) }
                        .takeIf { supportsReadingDates },
                )
                TrackCard(
                    tracker = item.tracker,
                    title = item.track.title,
                    // AM (hide the details for seasons) -->
                    details = details.takeUnless { isSeason },
                    // <-- AM
                    private = item.track.private,
                    onNewSearch = { onNewSearch(item) },
                    onOpenInBrowser = { onOpenInBrowser(item) },
                    onRemoved = { onRemoved(item) },
                    onCopyLink = { onCopyLink(item) },
                    onTogglePrivate = { onTogglePrivate(item) }
                        .takeIf { supportsPrivate },
                )
            } else {
                EmptyTrackCard(
                    tracker = item.tracker,
                    onNewSearch = { onNewSearch(item) },
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun TrackInfoDialogHomePreviews(
    @PreviewParameter(AnimeTrackInfoDialogHomePreviewProvider::class)
    content: @Composable () -> Unit,
) {
    TachiyomiPreviewTheme { content() }
}
