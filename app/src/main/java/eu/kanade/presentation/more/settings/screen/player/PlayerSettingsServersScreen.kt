package eu.kanade.presentation.more.settings.screen.player

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import eu.kanade.core.util.ifAnimeSourcesLoaded
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.screen.SearchableSettings
import eu.kanade.presentation.player.components.HosterPriorityDialog
import eu.kanade.presentation.player.components.ServerCatalog
import eu.kanade.presentation.player.components.loadServerCatalog
import eu.kanade.tachiyomi.ui.player.loader.HosterPriority
import eu.kanade.tachiyomi.ui.player.settings.PlayerPreferences
import eu.kanade.tachiyomi.util.formatBinarySize
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.serialization.Serializable
import mihon.app.di.appGraph
import mihon.core.navigation.LocalNavigator
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.i18n.MR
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
        val navigator = LocalNavigator.current
        val playerPreferences = remember(context) { context.appGraph.playerPreferences }

        return listOf(
            getServersGroup(playerPreferences = playerPreferences),
            getLoadingGroup(playerPreferences = playerPreferences),
            Preference.PreferenceGroup(
                title = stringResource(MR.strings.label_more),
                preferenceItems = listOf(
                    Preference.PreferenceItem.TextPreference(
                        title = stringResource(TLMR.strings.pref_player_servers_more),
                        subtitle = stringResource(TLMR.strings.pref_player_servers_more_summary),
                        onClick = { navigator.push(PlayerSettingsServersMoreScreen) },
                    ),
                    Preference.PreferenceItem.TextPreference(
                        title = stringResource(TLMR.strings.pref_player_stored),
                        subtitle = stringResource(TLMR.strings.pref_player_stored_summary),
                        onClick = { navigator.push(PlayerSettingsStoredScreen) },
                    ),
                ),
            ),
        )
    }

    @Composable
    private fun getServersGroup(playerPreferences: PlayerPreferences): Preference.PreferenceGroup {
        val context = LocalContext.current
        val switchOnFailure = playerPreferences.switchOnFailure()
        val priorityPref = playerPreferences.hosterPriority()
        val priority by priorityPref.collectAsState()
        val disabledPref = playerPreferences.disabledHosters()
        val disabled by disabledPref.collectAsState()
        val savedHosters = remember(priority, disabled) {
            (HosterPriority.parseNames(priority) + HosterPriority.parseNames(disabled)).distinctBy { it.lowercase() }
        }
        val disabledHosters = remember(disabled) { HosterPriority.parseNames(disabled).toSet() }
        var showPriorityDialog by rememberSaveable { mutableStateOf(false) }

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
            title = stringResource(AYMR.strings.hoster_priority_servers),
            preferenceItems = listOf(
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
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.rememberLastVideo(),
                    title = stringResource(TLMR.strings.pref_remember_last_video),
                    subtitle = stringResource(TLMR.strings.pref_remember_last_video_summary),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = switchOnFailure,
                    title = stringResource(AYMR.strings.pref_hosters_switch_on_error),
                    subtitle = stringResource(AYMR.strings.pref_hosters_switch_on_error_summary),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.reloadLinksWhenNoneWork(),
                    title = stringResource(TLMR.strings.pref_reload_links_when_none_work),
                    subtitle = stringResource(TLMR.strings.pref_reload_links_when_none_work_summary),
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
    private fun getLoadingGroup(playerPreferences: PlayerPreferences): Preference.PreferenceGroup {
        val context = LocalContext.current
        val maxMegabytes = playerPreferences.videoCacheMaxMegabytes()
        val videoCacheEnabled = maxMegabytes.collectAsState().value > 0

        return Preference.PreferenceGroup(
            title = stringResource(TLMR.strings.pref_player_loading),
            preferenceItems = listOf(
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.fastVideoStart(),
                    title = stringResource(TLMR.strings.pref_fast_video_start),
                    subtitle = stringResource(TLMR.strings.pref_fast_video_start_summary),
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
                    preference = playerPreferences.retryFailedVideoParts(),
                    title = stringResource(TLMR.strings.pref_retry_failed_video_parts),
                    subtitle = stringResource(TLMR.strings.pref_retry_failed_video_parts_summary),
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
                Preference.PreferenceItem.InfoPreference(stringResource(TLMR.strings.pref_player_loading_info)),
            ),
        )
    }
}

private val VIDEO_CACHE_SIZES_MB = listOf(0, 256, 512, 1024, 2048, 4096)
private val PLAYER_BUFFER_SIZES_MB = listOf(0, 32, 64, 128, 256)
