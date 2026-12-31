package eu.kanade.presentation.more.settings.screen.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.screen.SearchableSettings
import eu.kanade.tachiyomi.ui.player.cache.VideoCacheProxy
import eu.kanade.tachiyomi.ui.player.loader.HosterCache
import eu.kanade.tachiyomi.ui.player.settings.HOSTER_CACHE_DURATIONS
import eu.kanade.tachiyomi.ui.player.settings.HOSTER_LIST_CACHE_DURATIONS
import eu.kanade.tachiyomi.ui.player.settings.hosterCacheDurationLabel
import eu.kanade.tachiyomi.util.formatBinarySize
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.serialization.Serializable
import mihon.app.di.appGraph
import tachiyomi.core.common.util.lang.launchIO
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.core.common.util.lang.withUIContext
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/** How long links and videos of the player are kept. */
@Serializable
data object PlayerSettingsStoredScreen : SearchableSettings {

    @ReadOnlyComposable
    @Composable
    override fun getTitleRes() = TLMR.strings.pref_player_stored

    @Composable
    override fun getPreferences(): List<Preference> {
        val context = LocalContext.current
        val playerPreferences = remember(context) { context.appGraph.playerPreferences }
        val cacheMinutes = playerPreferences.hosterCacheMinutes()
        val scope = rememberCoroutineScope()
        var linkCacheBytes by remember { mutableLongStateOf(0L) }
        var usedBytes by remember { mutableLongStateOf(0L) }
        LaunchedEffect(Unit) {
            linkCacheBytes = withIOContext { HosterCache.shared(context).sizeBytes() }
            usedBytes = withIOContext { VideoCacheProxy.sharedStore(context).sizeBytes() }
        }

        return listOf(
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
            Preference.PreferenceItem.SwitchPreference(
                preference = playerPreferences.clearVideoCacheWhenDone(),
                title = stringResource(TLMR.strings.pref_clear_video_cache_when_done),
                subtitle = stringResource(TLMR.strings.pref_clear_video_cache_when_done_summary),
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
        )
    }
}
