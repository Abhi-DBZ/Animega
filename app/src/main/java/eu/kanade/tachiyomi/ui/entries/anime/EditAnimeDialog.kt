package eu.kanade.tachiyomi.ui.entries.anime

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import aniyomi.util.dropBlank
import eu.kanade.presentation.entries.components.EditEntryForm
import eu.kanade.presentation.entries.components.EditEntryState
import eu.kanade.presentation.entries.components.OriginalEntryInfo
import eu.kanade.presentation.track.components.TrackLogoIcon
import eu.kanade.tachiyomi.animesource.model.SAnime
import eu.kanade.tachiyomi.data.track.EnhancedAnimeTracker
import eu.kanade.tachiyomi.data.track.Tracker
import eu.kanade.tachiyomi.data.track.TrackerManager
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.coroutines.launch
import logcat.LogPriority
import mihon.app.di.appGraph
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.track.anime.interactor.GetAnimeTracks
import tachiyomi.domain.track.anime.model.AnimeTrack
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.TextButton
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.source.local.entries.anime.isLocal

@Composable
fun EditAnimeDialog(
    anime: Anime,
    onDismissRequest: () -> Unit,
    onPositiveClick: (
        title: String?,
        author: String?,
        artist: String?,
        description: String?,
        tags: List<String>?,
        status: Long?,
    ) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state = remember { anime.toEditState() }
    // More than one to choose from, null while there is nothing to choose
    var trackChoices by remember { mutableStateOf<List<Pair<AnimeTrack, Tracker>>?>(null) }

    EditEntryForm(
        cover = anime,
        state = state,
        original = remember(anime) { anime.originalInfo() },
        onFillFromTracker = {
            scope.launch {
                val tracks = getTracks(anime, context.appGraph.getAnimeTracks, context.appGraph.trackerManager)
                when (tracks.size) {
                    0 -> context.toast(context.stringResource(TLMR.strings.entry_not_tracked))
                    1 -> fillFromTracker(context, state, tracks.first().first, tracks.first().second)
                    else -> trackChoices = tracks
                }
            }
        },
        onResetTags = { state.changeTags(anime.originalTags()) },
        onResetInfo = {
            state.clearTexts()
            state.changeTags(anime.originalTags())
        },
        onSave = {
            onPositiveClick(
                state.title,
                state.author,
                state.artist,
                state.description,
                state.tags.toList(),
                Statuses[state.statusIndex]?.toLong(),
            )
            onDismissRequest()
        },
        onDismissRequest = onDismissRequest,
    )

    trackChoices?.let { tracks ->
        TrackerSelectDialog(
            tracks = tracks,
            onDismissRequest = { trackChoices = null },
            onTrackerSelect = { tracker, track ->
                scope.launch { fillFromTracker(context, state, track, tracker) }
            },
        )
    }
}

@Composable
fun TrackerSelectDialog(
    tracks: List<Pair<AnimeTrack, Tracker>>,
    onDismissRequest: () -> Unit,
    onTrackerSelect: (
        tracker: Tracker,
        track: AnimeTrack,
    ) -> Unit,
) {
    AlertDialog(
        modifier = Modifier.fillMaxWidth(),
        onDismissRequest = onDismissRequest,
        confirmButton = {
            TextButton(onClick = onDismissRequest) {
                Text(text = stringResource(MR.strings.action_cancel))
            }
        },
        title = {
            Text(text = stringResource(TLMR.strings.select_tracker))
        },
        text = {
            FlowRow(
                modifier = Modifier.padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                tracks.forEach { (track, tracker) ->
                    TrackLogoIcon(
                        tracker,
                        onClick = {
                            onTrackerSelect(tracker, track)
                            onDismissRequest()
                        },
                    )
                }
            }
        },
    )
}

/** In the order of the labels in the form, where the first one keeps the status of the source. */
private val Statuses = listOf(
    null,
    SAnime.ONGOING,
    SAnime.COMPLETED,
    SAnime.LICENSED,
    SAnime.PUBLISHING_FINISHED,
    SAnime.CANCELLED,
    SAnime.ON_HIATUS,
)

/** Fields hold only what differs from the source. A local title has no source, so there they hold everything. */
private fun Anime.toEditState(): EditEntryState {
    val isLocal = isLocal()
    return EditEntryState(
        title = title.takeIf { it != if (isLocal) url else ogTitle }.orEmpty(),
        author = author.takeIf { isLocal || it != ogAuthor }.orEmpty(),
        artist = artist.takeIf { isLocal || it != ogArtist }.orEmpty(),
        description = description.takeIf { isLocal || it != ogDescription }.orEmpty(),
        tags = genre.orEmpty().dropBlank(),
        statusIndex = if (status == ogStatus) 0 else statusIndex(status.toInt()),
    )
}

@Suppress("MagicNumber")
private fun statusIndex(status: Int): Int = when (status) {
    // As the numbers were before
    61 -> Statuses.indexOf(SAnime.PUBLISHING_FINISHED)

    62 -> Statuses.indexOf(SAnime.CANCELLED)

    63 -> Statuses.indexOf(SAnime.ON_HIATUS)

    else -> Statuses.indexOf(status).coerceAtLeast(0)
}

private fun Anime.originalInfo(): OriginalEntryInfo {
    if (isLocal()) return OriginalEntryInfo(title = url, author = "", artist = "", description = "")
    return OriginalEntryInfo(
        title = ogTitle,
        author = ogAuthor.orEmpty(),
        artist = ogArtist.orEmpty(),
        description = ogDescription.orEmpty(),
    )
}

private fun Anime.originalTags(): List<String> {
    return if (genre.isNullOrEmpty() || isLocal()) emptyList() else ogGenre.orEmpty()
}

private suspend fun getTracks(
    anime: Anime,
    getTracks: GetAnimeTracks,
    trackerManager: TrackerManager,
): List<Pair<AnimeTrack, Tracker>> {
    return getTracks.await(anime.id)
        .mapNotNull { track -> trackerManager.get(track.trackerId)?.let { track to it } }
        .filterNot { (_, tracker) -> tracker is EnhancedAnimeTracker }
}

private suspend fun fillFromTracker(context: Context, state: EditEntryState, track: AnimeTrack, tracker: Tracker) {
    try {
        val metadata = tracker.getAnimeMetadata(track) ?: return
        metadata.title?.takeIf { it.isNotBlank() }?.let { state.title = it }
        metadata.authors?.takeIf { it.isNotBlank() }?.let { state.author = it }
        metadata.artists?.takeIf { it.isNotBlank() }?.let { state.artist = it }
        metadata.description?.takeIf { it.isNotBlank() }?.let { state.description = it }
    } catch (e: Throwable) {
        tracker.logcat(LogPriority.ERROR, e)
        context.toast(context.stringResource(MR.strings.track_error, tracker.name, e.message ?: ""))
    }
}
