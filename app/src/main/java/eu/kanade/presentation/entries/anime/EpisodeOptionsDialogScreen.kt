package eu.kanade.presentation.entries.anime

import android.content.ClipData
import android.content.Context
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.toClipEntry
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.icerock.moko.resources.StringResource
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactoryKey
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import eu.kanade.presentation.components.AdaptiveSheet
import eu.kanade.presentation.components.DropdownMenu
import eu.kanade.presentation.components.TabbedDialogPaddings
import eu.kanade.presentation.entries.anime.components.cast.CastSendDialog
import eu.kanade.presentation.entries.anime.components.cast.rememberCastSendState
import eu.kanade.tachiyomi.animesource.AnimeSource
import eu.kanade.tachiyomi.animesource.model.Hoster
import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.data.download.anime.DownloadVideoChoice
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.HosterState
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.QualitySheetHosterContent
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.QualitySheetVideoContent
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.anyLoading
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.getChangedAt
import eu.kanade.tachiyomi.ui.player.loader.EpisodeLoader
import eu.kanade.tachiyomi.ui.player.loader.HosterCache
import eu.kanade.tachiyomi.ui.player.loader.HosterLoader
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import logcat.LogPriority
import mihon.app.di.appGraph
import tachiyomi.core.common.util.lang.launchIO
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.download.service.DownloadPreferences
import tachiyomi.domain.entries.anime.interactor.GetAnime
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.items.episode.interactor.GetEpisode
import tachiyomi.domain.items.episode.model.Episode
import tachiyomi.domain.source.anime.service.AnimeSourceManager
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.LabeledCheckbox
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.seconds

@Composable
fun EpisodeOptionsDialogScreen(
    useExternalDownloader: Boolean,
    episodeTitle: String,
    episodeId: Long,
    animeId: Long,
    sourceId: Long,
    onDismissRequest: () -> Unit,
) {
    val sm = assistedMetroViewModel<EpisodeOptionsDialogScreenModel, EpisodeOptionsDialogScreenModel.Factory> {
        create(
            episodeId = episodeId,
            animeId = animeId,
            sourceId = sourceId,
        )
    }

    val episode by sm.episode.collectAsState()
    val anime by sm.anime.collectAsState()
    val hosterState by sm.hosterState.collectAsState()
    val hosterExpandedList by sm.hosterExpandedList.collectAsState()
    val selectedHosterVideoIndex by sm.selectedHosterVideoIndex.collectAsState()
    val usesForAll by sm.usesForAll.collectAsState()

    AdaptiveSheet(onDismissRequest = onDismissRequest) {
        EpisodeOptionsDialog(
            useExternalDownloader = useExternalDownloader,
            episodeTitle = episodeTitle,
            episode = episode,
            anime = anime,
            usesForAll = usesForAll,
            resultList = hosterState,
            expandedList = hosterExpandedList,
            selectedHosterVideoIndex = selectedHosterVideoIndex,
            onUseForAll = sm::onUseForAll,
            onSaveChoice = sm::saveChoice,
            onClickHoster = sm::onClickHoster,
            onReloadHosters = sm::reloadHostersWithoutCache,
            onClickVideo = sm::onClickVideo,
            getHosterList = sm::getHosterList,
            onDismissRequest = onDismissRequest,
        )
    }
}

// A hoster that never answers (a stuck extractor, an unsolved challenge) kept the sheet loading.
private val HOSTER_TIMEOUT = 30.seconds

@AssistedInject
class EpisodeOptionsDialogScreenModel(
    private val context: Context,
    @Assisted episodeId: Long,
    @Assisted animeId: Long,
    @Assisted sourceId: Long,
    private val sourceManager: AnimeSourceManager,
    downloadPreferences: DownloadPreferences,
    getEpisode: GetEpisode,
    getAnime: GetAnime,
) : ViewModel() {

    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class)
    interface Factory : ManualViewModelAssistedFactory {
        fun create(
            episodeId: Long,
            animeId: Long,
            sourceId: Long,
        ): EpisodeOptionsDialogScreenModel
    }

    private val _hosterState = MutableStateFlow<Result<List<HosterState>>?>(null)
    val hosterState = _hosterState.asStateFlow()
    private val _hosterExpandedList = MutableStateFlow<List<Boolean>>(emptyList())
    val hosterExpandedList = _hosterExpandedList.asStateFlow()
    private val _selectedHosterVideoIndex = MutableStateFlow(Pair(-1, -1))
    val selectedHosterVideoIndex = _selectedHosterVideoIndex.asStateFlow()
    private val currentVideo = MutableStateFlow<Video?>(null)

    private val videoChoice = downloadPreferences.videoChoice(animeId)
    private val _usesForAll = MutableStateFlow(videoChoice.isSet())
    val usesForAll = _usesForAll.asStateFlow()

    // Once the user picked a video, servers that finish loading later don't change it
    @Volatile
    private var hasUserPicked = false

    private val _episode = MutableStateFlow<Episode?>(null)
    val episode = _episode.asStateFlow()
    private val _anime = MutableStateFlow<Anime?>(null)
    val anime = _anime.asStateFlow()

    @Suppress("ktlint:standard:backing-property-naming")
    private val _hosterList = MutableStateFlow<List<Hoster>>(emptyList())

    @Suppress("ktlint:standard:backing-property-naming")
    private val _source = MutableStateFlow<AnimeSource?>(null)

    private var loadJob: Job? = null

    init {
        viewModelScope.launchIO {
            _episode.update { _ -> getEpisode.await(episodeId)!! }
            _anime.update { _ -> getAnime.await(animeId)!! }
            _source.update { _ -> sourceManager.getOrStub(sourceId) }
            loadHosters(useCache = true)
        }
    }

    /**
     * Fetches the hosters again, skipping the cached hoster and video lists, e.g. when the links
     * of the list have expired. The previous load is stopped first.
     */
    fun reloadHostersWithoutCache() {
        val episode = _episode.value ?: return
        val source = _source.value ?: return
        val previousLoad = loadJob
        hasUserPicked = false
        _selectedHosterVideoIndex.update { _ -> Pair(-1, -1) }
        _hosterState.update { values ->
            values?.getOrNull()?.let { states -> Result.success(states.map { HosterState.Loading(it.name) }) }
                ?: values
        }
        loadHosters(useCache = false) {
            HosterCache.shared(context).invalidateEpisodeAfter(previousLoad, source.id, episode.url)
        }
    }

    private fun loadHosters(useCache: Boolean, beforeLoading: suspend () -> Unit = {}) {
        loadJob = viewModelScope.launchIO {
            beforeLoading()
            val hasFoundPreferredVideo = AtomicBoolean(false)
            val episode = _episode.value!!
            val anime = _anime.value!!
            val source = _source.value!!
            val choice = DownloadVideoChoice.parse(videoChoice.get())

            val hosterListResult = withIOContext {
                try {
                    Result.success(EpisodeLoader.getHosters(context, episode, anime, source, useCache))
                } catch (e: Exception) {
                    Result.failure(e)
                }
            }

            if (hosterListResult.isFailure) {
                _hosterState.update { _ -> Result.failure(hosterListResult.exceptionOrNull()!!) }
                return@launchIO
            }

            val hosterList = hosterListResult.getOrThrow()
            _hosterList.update { _ -> hosterList }
            _hosterExpandedList.update { _ ->
                List(hosterList.size) { true }
            }

            val initialHosterState = hosterList.map { hoster ->
                if (hoster.videoList == null) {
                    HosterState.Loading(hoster.hosterName)
                } else {
                    val videoList = hoster.videoList!!
                    HosterState.Ready(
                        hoster.hosterName,
                        videoList,
                        List(videoList.size) { Video.State.LOAD_VIDEO },
                    )
                }
            }

            _hosterState.update { _ -> Result.success(initialHosterState) }

            try {
                hosterList.mapIndexed { hosterIdx, hoster ->
                    async {
                        val hosterState = loadHoster(source, hoster, useCache = useCache)

                        _hosterState.updateAt(hosterIdx, hosterState)

                        if (hosterState is HosterState.Ready) {
                            val prefIndex = when {
                                choice == null -> hosterState.videoList.indexOfFirst { it.preferred }
                                choice.isServer(hosterState.name) -> choice.bestMatch(hosterState.titles())
                                else -> -1
                            }
                            if (prefIndex != -1 && !hasUserPicked) {
                                if (hasFoundPreferredVideo.compareAndSet(false, true)) {
                                    val success =
                                        loadVideo(source, hosterState.videoList[prefIndex], hosterIdx, prefIndex)
                                    if (!success) {
                                        hasFoundPreferredVideo.set(false)
                                    }
                                }
                            }
                        }
                    }
                }.awaitAll()

                if (hasFoundPreferredVideo.compareAndSet(false, true)) {
                    if (!hasUserPicked && selectedHosterVideoIndex.value == Pair(-1, -1)) {
                        val hosterStateList = hosterState.value!!.getOrThrow()
                        val (hosterIdx, videoIdx) = choice?.let { findOnAnyServer(it, hosterStateList) }
                            ?: HosterLoader.selectBestVideo(hosterStateList)
                        if (hosterIdx == -1) {
                            _hosterState.update { _ ->
                                Result.failure(NoSuchElementException("No available videos"))
                            }
                            return@launchIO
                        }

                        val video = (hosterStateList[hosterIdx] as HosterState.Ready).videoList[videoIdx]

                        loadVideo(source, video, hosterIdx, videoIdx)
                    }
                }
            } catch (e: CancellationException) {
                _hosterState.update { _ ->
                    Result.success(hosterList.map { HosterState.Idle(it.hosterName) })
                }

                throw e
            }
        }
    }

    private fun HosterState.Ready.titles(): List<String> = videoList.map { it.videoTitle }

    private fun findOnAnyServer(choice: DownloadVideoChoice, hosters: List<HosterState>): Pair<Int, Int>? =
        hosters.withIndex().firstNotNullOfOrNull { (hosterIdx, hoster) ->
            val videoIdx = (hoster as? HosterState.Ready)?.let { choice.bestMatch(it.titles()) } ?: -1
            if (videoIdx != -1) hosterIdx to videoIdx else null
        }

    // A source's own timeout surfaces as a cancellation; only the sheet closing may stop the others,
    // so anything else, like a hoster that never answers, ends as an error instead of a stuck load.
    private suspend fun loadHoster(
        source: AnimeSource,
        hoster: Hoster,
        force: Boolean = false,
        useCache: Boolean = true,
    ): HosterState =
        withTimeoutOrNull(HOSTER_TIMEOUT) {
            try {
                EpisodeLoader.loadHosterVideos(context, source, hoster, force = force, useCache = useCache)
            } catch (e: CancellationException) {
                ensureActive()
                HosterState.Error(hoster.hosterName)
            }
        } ?: HosterState.Error(hoster.hosterName)

    private suspend fun resolveVideo(source: AnimeSource, video: Video): Video? =
        withTimeoutOrNull(HOSTER_TIMEOUT) {
            try {
                HosterLoader.getResolvedVideo(source, video)
            } catch (e: CancellationException) {
                ensureActive()
                null
            }
        }

    private suspend fun loadVideo(source: AnimeSource, video: Video, hosterIndex: Int, videoIndex: Int): Boolean {
        val selectedHosterState = (_hosterState.value!!.getOrThrow()[hosterIndex] as? HosterState.Ready) ?: return false

        val oldSelectedIndex = _selectedHosterVideoIndex.value
        _selectedHosterVideoIndex.update { _ -> Pair(hosterIndex, videoIndex) }

        setVideo(hosterIndex, videoIndex, video, Video.State.LOAD_VIDEO)

        val resolvedVideo = if (selectedHosterState.videoState[videoIndex] != Video.State.READY) {
            resolveVideo(source, video)
        } else {
            video
        }

        if (resolvedVideo == null || resolvedVideo.videoUrl.isEmpty()) {
            setVideo(hosterIndex, videoIndex, video, Video.State.ERROR)
            // Another video was picked in the meantime
            if (_selectedHosterVideoIndex.value != Pair(hosterIndex, videoIndex)) return false
            if (currentVideo.value == null) {
                val hosterStateList = hosterState.value?.getOrNull() ?: return false

                val (newHosterIdx, newVideoIdx) = HosterLoader.selectBestVideo(hosterStateList)
                if (newHosterIdx == -1) {
                    _hosterState.update { _ ->
                        Result.failure(NoSuchElementException("No available videos"))
                    }
                    return false
                }

                val newVideo = (hosterStateList[newHosterIdx] as HosterState.Ready).videoList[newVideoIdx]

                return loadVideo(source, newVideo, newHosterIdx, newVideoIdx)
            } else {
                _selectedHosterVideoIndex.update { _ -> oldSelectedIndex }
                return false
            }
        }

        setVideo(hosterIndex, videoIndex, resolvedVideo, Video.State.READY)
        currentVideo.update { _ -> resolvedVideo }

        return true
    }

    /** Changes only this video, as others of the same server can be loading too. */
    private fun setVideo(hosterIndex: Int, videoIndex: Int, video: Video, state: Video.State) {
        _hosterState.update { values ->
            val hosters = values?.getOrNull() ?: return@update values
            val hoster = hosters.getOrNull(hosterIndex) as? HosterState.Ready ?: return@update values
            if (videoIndex !in hoster.videoList.indices) return@update values
            Result.success(
                hosters.toMutableList().apply { this[hosterIndex] = hoster.getChangedAt(videoIndex, video, state) },
            )
        }
    }

    private fun <T> MutableStateFlow<Result<List<T>>?>.updateAt(index: Int, newValue: T) {
        this.update { values ->
            values?.getOrNull()?.let {
                Result.success(
                    it.toMutableList().apply {
                        this[index] = newValue
                    },
                )
            } ?: values
        }
    }

    fun onUseForAll(value: Boolean) {
        _usesForAll.update { _ -> value }
    }

    /** Remembers the video that starts downloading for the whole anime, or forgets the earlier one. */
    fun saveChoice(hosterName: String, video: Video) {
        if (usesForAll.value) {
            videoChoice.set(DownloadVideoChoice(hosterName, video.videoTitle).serialize())
        } else {
            videoChoice.delete()
        }
    }

    fun onClickHoster(hosterIndex: Int) {
        val hosterState = hosterState.value?.getOrNull()?.getOrNull(hosterIndex) ?: return

        when {
            hosterState.canReload -> {
                val hosterName = hosterState.name
                _hosterState.updateAt(hosterIndex, HosterState.Loading(hosterName))

                viewModelScope.launchIO {
                    val newHosterState =
                        loadHoster(_source.value!!, _hosterList.value[hosterIndex], force = true, useCache = false)
                    _hosterState.updateAt(hosterIndex, newHosterState)
                }
            }

            hosterState is HosterState.Ready -> {
                _hosterExpandedList.update { values ->
                    values.toMutableList().apply {
                        this[hosterIndex] = !hosterExpandedList.value[hosterIndex]
                    }
                }
            }
        }
    }

    fun onClickVideo(hosterIndex: Int, videoIndex: Int) {
        val hoster = _hosterState.value?.getOrNull()?.getOrNull(hosterIndex) as? HosterState.Ready ?: return
        val video = hoster.videoList.getOrNull(videoIndex) ?: return
        if (hoster.videoState[videoIndex] == Video.State.LOAD_VIDEO) return

        hasUserPicked = true
        viewModelScope.launchIO { loadVideo(_source.value!!, video, hosterIndex, videoIndex) }
    }

    fun getHosterList(): List<Hoster>? {
        val hosterStateList = hosterState.value?.getOrNull() ?: return null
        return _hosterList.value.mapIndexed { index, h ->
            if (hosterStateList[index] is HosterState.Ready) {
                Hoster(
                    hosterName = h.hosterName,
                    hosterUrl = h.hosterUrl,
                    videoList = (hosterStateList[index] as HosterState.Ready).videoList,
                    internalData = h.internalData,
                    memo = h.memo,
                )
            } else {
                h
            }
        }
    }
}

@Composable
fun EpisodeOptionsDialog(
    useExternalDownloader: Boolean,
    episodeTitle: String,
    episode: Episode?,
    anime: Anime?,
    usesForAll: Boolean,
    resultList: Result<List<HosterState>>? = null,
    expandedList: List<Boolean>,
    selectedHosterVideoIndex: Pair<Int, Int>,
    onUseForAll: (Boolean) -> Unit,
    onSaveChoice: (String, Video) -> Unit,
    onClickHoster: (Int) -> Unit,
    onReloadHosters: () -> Unit,
    onClickVideo: (Int, Int) -> Unit,
    getHosterList: () -> List<Hoster>?,
    onDismissRequest: () -> Unit,
) {
    val context = LocalContext.current
    val downloadManager = context.appGraph.animeDownloadManager

    val hosterStateList = resultList?.getOrNull()
    val (hosterIndex, videoIndex) = selectedHosterVideoIndex
    val selectedHoster = hosterStateList?.getOrNull(hosterIndex) as? HosterState.Ready
    val selectedVideo = selectedHoster?.videoList?.getOrNull(videoIndex)
        ?.takeIf { selectedHoster.videoState[videoIndex] == Video.State.READY }

    // Closing from composition ran on every recomposition, and each one popped another screen.
    val noVideos = resultList?.isFailure == true || hosterStateList?.isEmpty() == true
    LaunchedEffect(noVideos) {
        if (!noVideos) return@LaunchedEffect
        logcat(LogPriority.ERROR) { "Error getting links" }
        context.toast(AYMR.strings.no_available_videos)
        onDismissRequest()
    }

    // With changeDownloader, the other one than in the settings
    val download: (Boolean) -> Unit = { changeDownloader ->
        if (anime != null && episode != null && selectedHoster != null && selectedVideo != null) {
            onSaveChoice(selectedHoster.name, selectedVideo)
            downloadManager.downloadEpisodes(anime, listOf(episode), true, changeDownloader, selectedVideo)
            onDismissRequest()
        }
    }

    Column(
        modifier = Modifier
            .animateContentSize()
            .fillMaxWidth()
            .padding(vertical = MaterialTheme.padding.medium),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
    ) {
        SheetHeader(
            title = listOfNotNull(anime?.title, episodeTitle).joinToString(" • "),
            isLoading = hosterStateList?.anyLoading() ?: true,
            onReload = onReloadHosters,
        ) {
            if (anime != null && episode != null) {
                VideoMenu(
                    useExternalDownloader = useExternalDownloader,
                    episode = episode,
                    anime = anime,
                    video = selectedVideo,
                    videoIndex = selectedHosterVideoIndex,
                    onChangeDownloader = { download(true) },
                    getHosterList = getHosterList,
                    onDismissRequest = onDismissRequest,
                )
            }
        }

        if (hosterStateList.isNullOrEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        } else {
            VideoList(
                hosterStateList = hosterStateList,
                expandedList = expandedList,
                selectedHosterVideoIndex = selectedHosterVideoIndex,
                onClickHoster = onClickHoster,
                onClickVideo = onClickVideo,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .padding(horizontal = MaterialTheme.padding.medium)
                    .heightIn(max = 480.dp),
            )
        }

        Column(modifier = Modifier.padding(horizontal = TabbedDialogPaddings.Horizontal)) {
            LabeledCheckbox(
                label = stringResource(TLMR.strings.download_video_remember),
                checked = usesForAll,
                onCheckedChange = onUseForAll,
            )
            if (usesForAll) {
                Text(
                    text = stringResource(TLMR.strings.download_video_remember_summary),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = MaterialTheme.padding.small),
                )
            }
            Button(
                onClick = { download(false) },
                enabled = selectedVideo != null && anime != null && episode != null,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
            ) {
                val height = selectedVideo?.let { DownloadVideoChoice.heightOf(it.videoTitle) }
                Icon(
                    imageVector = Icons.Outlined.Download,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(MaterialTheme.padding.small))
                Text(
                    text = if (height != null) {
                        stringResource(TLMR.strings.download_video_title, "${height}p")
                    } else {
                        stringResource(MR.strings.action_download)
                    },
                )
            }
        }
    }
}

@Composable
private fun VideoList(
    hosterStateList: List<HosterState>,
    expandedList: List<Boolean>,
    selectedHosterVideoIndex: Pair<Int, Int>,
    onClickHoster: (Int) -> Unit,
    onClickVideo: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Same as the player's qualities sheet, so both list the same hosters.
    val playerPreferences = LocalContext.current.appGraph.playerPreferences
    val showFailedHosters by playerPreferences.showFailedHosters().collectAsState()
    val showEmptyHosters by playerPreferences.showEmptyHosters().collectAsState()

    val onlyHoster = hosterStateList.singleOrNull() as? HosterState.Ready
    if (onlyHoster != null && onlyHoster.name == Hoster.NO_HOSTER_LIST) {
        QualitySheetVideoContent(
            videoList = onlyHoster.videoList,
            videoState = onlyHoster.videoState,
            selectedVideoIndex = selectedHosterVideoIndex.second,
            onClickVideo = onClickVideo,
            modifier = modifier,
        )
    } else {
        QualitySheetHosterContent(
            hosterState = hosterStateList,
            expandedState = expandedList,
            selectedVideoIndex = selectedHosterVideoIndex,
            onClickHoster = onClickHoster,
            onReloadHoster = onClickHoster,
            onClickVideo = onClickVideo,
            displayHosters = Pair(showFailedHosters, showEmptyHosters),
            modifier = modifier,
        )
    }
}

@Composable
private fun SheetHeader(
    title: String,
    isLoading: Boolean,
    onReload: () -> Unit,
    menu: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier.padding(start = TabbedDialogPaddings.Horizontal, end = MaterialTheme.padding.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(MR.strings.action_download),
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onReload, enabled = !isLoading) {
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            } else {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = stringResource(AYMR.strings.player_hoster_reload),
                )
            }
        }
        menu()
    }
}

/** What else can be done with the selected [video]. */
@Composable
private fun VideoMenu(
    useExternalDownloader: Boolean,
    episode: Episode,
    anime: Anime,
    video: Video?,
    videoIndex: Pair<Int, Int>,
    onChangeDownloader: () -> Unit,
    getHosterList: () -> List<Hoster>?,
    onDismissRequest: () -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    // The play now or queue dialog lives in this sheet, which closes once the episode is sent.
    val castSendState = rememberCastSendState()
    CastSendDialog(castSendState)
    val copiedString = stringResource(AYMR.strings.copied_video_link_to_clipboard)
    var isExpanded by remember { mutableStateOf(false) }

    val copyLink: (Video) -> Unit = { selected ->
        scope.launch {
            var videoUrl = selected.videoUrl
            if (selected.usesHttpServer()) {
                val (success, port) = MainActivity.startHttpServerService(context, anime.source)
                if (success) {
                    videoUrl = selected.copyHttpServer(port).videoUrl
                }
            }
            clipboard.setClipEntry(ClipData.newPlainText(videoUrl, videoUrl).toClipEntry())
            context.toast(copiedString)
        }
    }
    val playExternally: (Video) -> Unit = { selected ->
        scope.launch {
            MainActivity.startPlayerActivity(context, anime.id, episode.id, true, anime.source, selected)
        }
        onDismissRequest()
    }
    val playInternally: (Video) -> Unit = { selected ->
        scope.launch {
            MainActivity.startPlayerActivity(
                context,
                anime.id,
                episode.id,
                false,
                anime.source,
                selected,
                videoIndex.first,
                videoIndex.second,
                getHosterList(),
            )
        }
        onDismissRequest()
    }
    val changeDownloader: (Video) -> Unit = { onChangeDownloader() }
    val cast: (Video) -> Unit = { selected ->
        if (context.appGraph.playerPreferences.enableCast().get()) {
            castSendState.send(anime, listOf(episode), selected, onDispatched = onDismissRequest)
        } else {
            context.toast(TLMR.strings.cast_disabled)
        }
    }

    Box {
        IconButton(onClick = { isExpanded = true }, enabled = video != null) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = stringResource(MR.strings.action_menu_overflow_description),
            )
        }
        DropdownMenu(expanded = isExpanded, onDismissRequest = { isExpanded = false }) {
            val otherDownloader = if (useExternalDownloader) {
                AYMR.strings.action_start_download_internally
            } else {
                AYMR.strings.action_start_download_externally
            }
            listOf<Pair<StringResource, (Video) -> Unit>>(
                otherDownloader to changeDownloader,
                MR.strings.copy to copyLink,
                AYMR.strings.action_play_internally to playInternally,
                AYMR.strings.action_play_externally to playExternally,
                TLMR.strings.action_cast to cast,
            ).forEach { (label, action) ->
                DropdownMenuItem(
                    text = { Text(text = stringResource(label)) },
                    onClick = {
                        isExpanded = false
                        video?.let(action)
                    },
                )
            }
        }
    }
}
