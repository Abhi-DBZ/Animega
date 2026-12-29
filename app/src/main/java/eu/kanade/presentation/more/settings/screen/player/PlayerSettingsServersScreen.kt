package eu.kanade.presentation.more.settings.screen.player

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import eu.kanade.core.util.ifAnimeSourcesLoaded
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.screen.SearchableSettings
import eu.kanade.presentation.player.components.HosterPriorityDialog
import eu.kanade.presentation.player.components.ServerCatalog
import eu.kanade.presentation.player.components.loadServerCatalog
import eu.kanade.tachiyomi.ui.player.cache.VideoCacheProxy
import eu.kanade.tachiyomi.ui.player.loader.HosterCache
import eu.kanade.tachiyomi.ui.player.loader.HosterPriority
import eu.kanade.tachiyomi.ui.player.settings.HOSTER_CACHE_DURATIONS
import eu.kanade.tachiyomi.ui.player.settings.HOSTER_LIST_CACHE_DURATIONS
import eu.kanade.tachiyomi.ui.player.settings.PlayerPreferences
import eu.kanade.tachiyomi.ui.player.settings.hosterCacheDurationLabel
import eu.kanade.tachiyomi.util.formatBinarySize
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.serialization.Serializable
import mihon.app.di.appGraph
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.core.common.util.lang.launchIO
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.core.common.util.lang.withUIContext
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

@Serializable
data object PlayerSettingsServersScreen : SearchableSettings {

    @ReadOnlyComposable
    @Composable
    override fun getTitleRes() = TLMR.strings.pref_player_servers

    @Composable
    override fun getPreferences(): List<Preference> {
        val context = LocalContext.current
        val playerPreferences = remember(context) { context.appGraph.playerPreferences }

        return listOf(
            getHosterGroup(playerPreferences = playerPreferences),
            getVideoCacheGroup(playerPreferences = playerPreferences),
        )
    }

    @Composable
    private fun getHosterGroup(playerPreferences: PlayerPreferences): Preference.PreferenceGroup {
        val showFailure = playerPreferences.showFailedHosters()
        val showEmpty = playerPreferences.showEmptyHosters()
        val switchOnFailure = playerPreferences.switchOnFailure()
        val priorityPref = playerPreferences.hosterPriority()
        val priority by priorityPref.collectAsState()
        val context = LocalContext.current
        val cacheMinutes = playerPreferences.hosterCacheMinutes()
        val disabledPref = playerPreferences.disabledHosters()
        val disabled by disabledPref.collectAsState()
        val savedHosters = remember(priority, disabled) {
            (HosterPriority.parseNames(priority) + HosterPriority.parseNames(disabled)).distinctBy { it.lowercase() }
        }
        val disabledHosters = remember(disabled) { HosterPriority.parseNames(disabled).toSet() }
        var showPriorityDialog by rememberSaveable { mutableStateOf(false) }
        var linkCacheBytes by remember { mutableLongStateOf(0L) }
        val scope = rememberCoroutineScope()
        LaunchedEffect(Unit) {
            linkCacheBytes = withIOContext { HosterCache.shared(context).sizeBytes() }
        }

        if (showPriorityDialog) {
            val sourcesLoaded = ifAnimeSourcesLoaded()
            val catalog by produceState<ServerCatalog?>(null, context, sourcesLoaded) {
                if (sourcesLoaded) value = withIOContext { loadServerCatalog(context) }
            }
            HosterPriorityDialog(
                hosterNames = catalog?.let { (savedHosters + it.names).distinctBy(String::lowercase) },
                sourcesByServer = catalog?.sources.orEmpty(),
                variantsByServer = catalog?.variants.orEmpty(),
                scopeLabel = stringResource(AYMR.strings.hoster_priority_global_scope),
                disabledNames = disabledHosters,
                onConfirm = { order, disabledNames ->
                    priorityPref.set(HosterPriority.joinNames(order))
                    disabledPref.set(HosterPriority.joinNames(disabledNames))
                    showPriorityDialog = false
                },
                onDismissRequest = { showPriorityDialog = false },
            )
        }

        return Preference.PreferenceGroup(
            title = stringResource(AYMR.strings.pref_hosters),
            preferenceItems = persistentListOf(
                Preference.PreferenceItem.SwitchPreference(
                    preference = showFailure,
                    title = stringResource(AYMR.strings.pref_hosters_show_failure),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = showEmpty,
                    title = stringResource(AYMR.strings.pref_hosters_show_empty),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.rememberLastVideo(),
                    title = stringResource(TLMR.strings.pref_remember_last_video),
                    subtitle = stringResource(TLMR.strings.pref_remember_last_video_summary),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.playFinishedDownload(),
                    title = stringResource(TLMR.strings.pref_play_finished_download),
                    subtitle = stringResource(TLMR.strings.pref_play_finished_download_summary),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = switchOnFailure,
                    title = stringResource(AYMR.strings.pref_hosters_switch_on_error),
                    subtitle = stringResource(AYMR.strings.pref_hosters_switch_on_error_summary),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.treatEarlyEndAsError(),
                    title = stringResource(TLMR.strings.pref_treat_early_end_as_error),
                    subtitle = stringResource(TLMR.strings.pref_treat_early_end_as_error_summary),
                ),
                Preference.PreferenceItem.TextPreference(
                    title = stringResource(AYMR.strings.pref_hosters_priority),
                    icon = Icons.Outlined.SwapVert,
                    subtitle = hosterPrioritySummary(savedHosters, disabled),
                    onClick = { showPriorityDialog = true },
                ),
                Preference.PreferenceItem.TextPreference(
                    title = stringResource(AYMR.strings.pref_hosters_priority_reset),
                    enabled = savedHosters.isNotEmpty(),
                    onClick = {
                        priorityPref.set("")
                        disabledPref.set("")
                    },
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = playerPreferences.hosterListCacheMinutes(),
                    entries = HOSTER_LIST_CACHE_DURATIONS
                        .associateWith { context.hosterCacheDurationLabel(it) }
                        .toImmutableMap(),
                    title = stringResource(AYMR.strings.pref_hoster_list_cache_duration),
                    subtitle = stringResource(AYMR.strings.pref_hoster_list_cache_duration_summary),
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = cacheMinutes,
                    entries = HOSTER_CACHE_DURATIONS
                        .associateWith { context.hosterCacheDurationLabel(it) }
                        .toImmutableMap(),
                    title = stringResource(AYMR.strings.pref_hoster_cache_duration),
                    subtitle = stringResource(AYMR.strings.pref_hoster_cache_duration_summary),
                ),
                Preference.PreferenceItem.TextPreference(
                    title = stringResource(AYMR.strings.pref_hoster_cache_clear),
                    subtitle = stringResource(
                        TLMR.strings.pref_video_cache_clear_summary,
                        formatBinarySize(linkCacheBytes),
                    ),
                    onClick = {
                        scope.launchIO {
                            HosterCache.shared(context).clear()
                            withUIContext {
                                linkCacheBytes = 0L
                                context.toast(AYMR.strings.pref_hoster_cache_cleared)
                            }
                        }
                    },
                ),
            ),
        )
    }

    @Composable
    private fun hosterPrioritySummary(hosters: List<String>, disabled: String): String {
        if (hosters.isEmpty()) return stringResource(AYMR.strings.hoster_priority_default_order)
        val manualCount = hosters.count(HosterPriority("", disabled)::isDisabled)
        return stringResource(AYMR.strings.hoster_priority_counts, hosters.size - manualCount, manualCount)
    }

    @Composable
    private fun getVideoCacheGroup(playerPreferences: PlayerPreferences): Preference.PreferenceGroup {
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val maxMegabytes = playerPreferences.videoCacheMaxMegabytes()
        val videoCacheEnabled = maxMegabytes.collectAsState().value > 0
        var usedBytes by remember { mutableLongStateOf(0L) }
        LaunchedEffect(Unit) {
            usedBytes = withIOContext { VideoCacheProxy.sharedStore(context).sizeBytes() }
        }

        return Preference.PreferenceGroup(
            title = stringResource(TLMR.strings.pref_video_cache),
            preferenceItems = persistentListOf(
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.clearVideoCacheWhenDone(),
                    title = stringResource(TLMR.strings.pref_clear_video_cache_when_done),
                    subtitle = stringResource(TLMR.strings.pref_clear_video_cache_when_done_summary),
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = playerPreferences.playerBufferMegabytes(),
                    entries = PLAYER_BUFFER_SIZES_MB
                        .associateWith { megabytes ->
                            if (megabytes == 0) {
                                context.stringResource(TLMR.strings.pref_player_buffer_auto)
                            } else {
                                formatBinarySize(megabytes * 1024L * 1024L)
                            }
                        }
                        .toImmutableMap(),
                    title = stringResource(TLMR.strings.pref_player_buffer),
                    subtitle = stringResource(TLMR.strings.pref_player_buffer_summary),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.fastVideoStart(),
                    title = stringResource(TLMR.strings.pref_fast_video_start),
                    subtitle = stringResource(TLMR.strings.pref_fast_video_start_summary),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.retryFailedVideoParts(),
                    title = stringResource(TLMR.strings.pref_retry_failed_video_parts),
                    subtitle = stringResource(TLMR.strings.pref_retry_failed_video_parts_summary),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.reloadLinksWhenNoneWork(),
                    title = stringResource(TLMR.strings.pref_reload_links_when_none_work),
                    subtitle = stringResource(TLMR.strings.pref_reload_links_when_none_work_summary),
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = maxMegabytes,
                    entries = VIDEO_CACHE_SIZES_MB
                        .associateWith { megabytes ->
                            if (megabytes == 0) {
                                context.stringResource(TLMR.strings.pref_video_cache_off)
                            } else {
                                formatBinarySize(megabytes * 1024L * 1024L)
                            }
                        }
                        .toImmutableMap(),
                    title = stringResource(TLMR.strings.pref_video_cache_size),
                    subtitle = stringResource(TLMR.strings.pref_video_cache_size_summary),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.prefetchVideoSegments(),
                    title = stringResource(TLMR.strings.pref_prefetch_video_segments),
                    subtitle = stringResource(TLMR.strings.pref_prefetch_video_segments_summary),
                    enabled = videoCacheEnabled,
                ),
                Preference.PreferenceItem.TextPreference(
                    title = stringResource(TLMR.strings.pref_video_cache_clear),
                    subtitle = stringResource(
                        TLMR.strings.pref_video_cache_clear_summary,
                        formatBinarySize(usedBytes),
                    ),
                    onClick = {
                        scope.launchIO {
                            VideoCacheProxy.sharedStore(context).clear()
                            usedBytes = 0L
                        }
                        context.toast(TLMR.strings.pref_video_cache_cleared)
                    },
                ),
            ),
        )
    }
}

private val VIDEO_CACHE_SIZES_MB = listOf(0, 256, 512, 1024, 2048, 4096)
private val PLAYER_BUFFER_SIZES_MB = listOf(0, 32, 64, 128, 256)
