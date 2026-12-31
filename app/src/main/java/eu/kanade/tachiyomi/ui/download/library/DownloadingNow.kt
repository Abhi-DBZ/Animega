package eu.kanade.tachiyomi.ui.download.library

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.download.library.catalog.ActiveDownload
import eu.kanade.presentation.download.library.catalog.DownloadingNowSection
import eu.kanade.tachiyomi.data.download.manga.model.MangaDownload
import eu.kanade.tachiyomi.ui.download.DownloadQueueEntry
import eu.kanade.tachiyomi.ui.download.anime.AnimeDownloadItemState
import eu.kanade.tachiyomi.ui.download.anime.AnimeDownloadQueueViewModel
import eu.kanade.tachiyomi.ui.download.manga.MangaDownloadQueueViewModel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import tachiyomi.domain.entries.anime.model.asAnimeCover
import tachiyomi.domain.entries.manga.model.asMangaCover

/**
 * The download that's running, or the next one while the queue is paused. Nothing if the queue is empty.
 *
 * @param onShownChange tells whether it's on the screen.
 */
@Composable
internal fun DownloadingNow(
    anime: Boolean,
    viewModel: DownloadedTitlesViewModel,
    onOpenQueue: () -> Unit,
    onShownChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val secretIds by remember(anime) { viewModel.secretIds(anime) }.collectAsStateWithLifecycle(initialValue = null)
    val hidden = secretIds ?: return
    val download = if (anime) activeAnimeDownload(hidden) else activeMangaDownload(hidden)
    if (download == null) return
    DisposableEffect(Unit) {
        onShownChange(true)
        onDispose { onShownChange(false) }
    }
    DownloadingNowSection(download = download, onOpenQueue = onOpenQueue, modifier = modifier)
}

@Composable
private fun activeAnimeDownload(hidden: Set<Long>): ActiveDownload? {
    val viewModel = metroViewModel<AnimeDownloadQueueViewModel>()
    val sections by viewModel.composeState.collectAsStateWithLifecycle()
    val progress by viewModel.queueProgress.collectAsStateWithLifecycle()
    val isRunning by viewModel.isDownloaderRunning.collectAsStateWithLifecycle()
    val downloads = remember(sections, hidden) {
        sections.flatMap { it.downloads }
            .filterIsInstance<DownloadQueueEntry.Anime>()
            .map { it.download }
            .filterNot { it.anime.id in hidden || it.anime.parentId?.let(hidden::contains) == true }
    }
    val states = progress.items
    val current = downloads.firstOrNull { states[it.episode.id].isWorking() } ?: downloads.firstOrNull() ?: return null
    val state = states[current.episode.id]
    return ActiveDownload(
        title = current.anime.title,
        item = current.episode.name,
        cover = current.anime.asAnimeCover(),
        isWorking = state.isWorking(),
        fraction = when (state) {
            is AnimeDownloadItemState.Downloading -> state.progress?.fraction
            is AnimeDownloadItemState.Converting -> state.fraction
            else -> null
        },
        queueSize = downloads.size,
        isPaused = !isRunning,
        onToggle = { if (isRunning) viewModel.pauseDownloads() else viewModel.startDownloads() },
    )
}

private fun AnimeDownloadItemState?.isWorking(): Boolean = when (this) {
    is AnimeDownloadItemState.Downloading,
    is AnimeDownloadItemState.Converting,
    AnimeDownloadItemState.Starting,
    -> true

    else -> false
}

@Composable
private fun activeMangaDownload(hidden: Set<Long>): ActiveDownload? {
    val viewModel = metroViewModel<MangaDownloadQueueViewModel>()
    val sections by viewModel.composeState.collectAsStateWithLifecycle()
    val isRunning by viewModel.isDownloaderRunning.collectAsStateWithLifecycle()
    val downloads = remember(sections, hidden) {
        sections.flatMap { it.downloads }
            .filterIsInstance<DownloadQueueEntry.Manga>()
            .map { it.download }
            .filterNot { it.manga.id in hidden }
    }
    val working by remember(downloads) {
        if (downloads.isEmpty()) {
            flowOf(-1)
        } else {
            combine(downloads.map { it.statusFlow }) { states -> states.indexOf(MangaDownload.State.DOWNLOADING) }
        }
    }.collectAsStateWithLifecycle(initialValue = -1)
    val current = downloads.getOrNull(working) ?: downloads.firstOrNull() ?: return null
    val isWorking = working >= 0
    val percent by remember(current, isWorking) {
        if (isWorking) current.progressFlow else flowOf(0)
    }.collectAsStateWithLifecycle(initialValue = 0)
    return ActiveDownload(
        title = current.manga.title,
        item = current.chapter.name,
        cover = current.manga.asMangaCover(),
        isWorking = isWorking,
        fraction = (percent / 100f).takeIf { percent > 0 },
        queueSize = downloads.size,
        isPaused = !isRunning,
        onToggle = { if (isRunning) viewModel.pauseDownloads() else viewModel.startDownloads() },
    )
}
