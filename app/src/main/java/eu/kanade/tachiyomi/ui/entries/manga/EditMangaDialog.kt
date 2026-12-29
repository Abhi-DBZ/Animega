package eu.kanade.tachiyomi.ui.entries.manga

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
import eu.kanade.tachiyomi.data.track.EnhancedMangaTracker
import eu.kanade.tachiyomi.data.track.Tracker
import eu.kanade.tachiyomi.data.track.TrackerManager
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.coroutines.launch
import logcat.LogPriority
import mihon.app.di.appGraph
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.entries.manga.model.Manga
import tachiyomi.domain.track.manga.interactor.GetMangaTracks
import tachiyomi.domain.track.manga.model.MangaTrack
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.TextButton
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.source.local.entries.manga.isLocal

@Composable
fun EditMangaDialog(
    manga: Manga,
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
    val state = remember { manga.toEditState() }
    // More than one to choose from, null while there is nothing to choose
    var trackChoices by remember { mutableStateOf<List<Pair<MangaTrack, Tracker>>?>(null) }

    EditEntryForm(
        cover = manga,
        state = state,
        original = remember(manga) { manga.originalInfo() },
        onFillFromTracker = {
            scope.launch {
                val tracks = getTracks(manga, context.appGraph.getMangaTracks, context.appGraph.trackerManager)
                when (tracks.size) {
                    0 -> context.toast(context.stringResource(TLMR.strings.entry_not_tracked))
                    1 -> fillFromTracker(context, state, tracks.first().first, tracks.first().second)
                    else -> trackChoices = tracks
                }
            }
        },
        onResetTags = { state.changeTags(manga.originalTags()) },
        onResetInfo = {
            state.clearTexts()
            state.changeTags(manga.originalTags())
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
    tracks: List<Pair<MangaTrack, Tracker>>,
    onDismissRequest: () -> Unit,
    onTrackerSelect: (
        tracker: Tracker,
        track: MangaTrack,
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
    SManga.ONGOING,
    SManga.COMPLETED,
    SManga.LICENSED,
    SManga.PUBLISHING_FINISHED,
    SManga.CANCELLED,
    SManga.ON_HIATUS,
)

/** Fields hold only what differs from the source. A local title has no source, so there they hold everything. */
private fun Manga.toEditState(): EditEntryState {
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
    61 -> Statuses.indexOf(SManga.PUBLISHING_FINISHED)

    62 -> Statuses.indexOf(SManga.CANCELLED)

    63 -> Statuses.indexOf(SManga.ON_HIATUS)

    else -> Statuses.indexOf(status).coerceAtLeast(0)
}

private fun Manga.originalInfo(): OriginalEntryInfo {
    if (isLocal()) return OriginalEntryInfo(title = url, author = "", artist = "", description = "")
    return OriginalEntryInfo(
        title = ogTitle,
        author = ogAuthor.orEmpty(),
        artist = ogArtist.orEmpty(),
        description = ogDescription.orEmpty(),
    )
}

private fun Manga.originalTags(): List<String> {
    return if (genre.isNullOrEmpty() || isLocal()) emptyList() else ogGenre.orEmpty()
}

private suspend fun getTracks(
    manga: Manga,
    getTracks: GetMangaTracks,
    trackerManager: TrackerManager,
): List<Pair<MangaTrack, Tracker>> {
    return getTracks.await(manga.id)
        .mapNotNull { track -> trackerManager.get(track.trackerId)?.let { track to it } }
        .filterNot { (_, tracker) -> tracker is EnhancedMangaTracker }
}

private suspend fun fillFromTracker(context: Context, state: EditEntryState, track: MangaTrack, tracker: Tracker) {
    try {
        val metadata = tracker.getMangaMetadata(track) ?: return
        metadata.title?.takeIf { it.isNotBlank() }?.let { state.title = it }
        metadata.authors?.takeIf { it.isNotBlank() }?.let { state.author = it }
        metadata.artists?.takeIf { it.isNotBlank() }?.let { state.artist = it }
        metadata.description?.takeIf { it.isNotBlank() }?.let { state.description = it }
    } catch (e: Throwable) {
        tracker.logcat(LogPriority.ERROR, e)
        context.toast(context.stringResource(MR.strings.track_error, tracker.name, e.message ?: ""))
    }
}
