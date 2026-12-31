package eu.kanade.presentation.more.settings.screen.player

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.screen.SearchableSettings
import eu.kanade.tachiyomi.ui.player.cast.CastBackend
import eu.kanade.tachiyomi.ui.player.cast.disconnectCast
import eu.kanade.tachiyomi.ui.player.settings.PlayerPreferences
import eu.kanade.tachiyomi.util.LocalHttpServerHolder
import eu.kanade.tachiyomi.util.LocalHttpServerService
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.serialization.Serializable
import mihon.app.di.appGraph
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

/** The smaller options for casting. */
@Serializable
data object PlayerSettingsCastMoreScreen : SearchableSettings {

    @ReadOnlyComposable
    @Composable
    override fun getTitleRes() = TLMR.strings.pref_cast_more

    @Composable
    override fun getPreferences(): List<Preference> {
        val context = LocalContext.current
        val appGraph = remember(context) { context.appGraph }

        return listOf(
            getPlaybackGroup(playerPreferences = appGraph.playerPreferences),
            getConnectionGroup(playerPreferences = appGraph.playerPreferences),
            getCastServerGroup(context, appGraph.localHttpServerHolder),
        )
    }

    @Composable
    private fun getPlaybackGroup(playerPreferences: PlayerPreferences): Preference.PreferenceGroup {
        val castEnabled by playerPreferences.enableCast().collectAsState()
        return Preference.PreferenceGroup(
            title = stringResource(TLMR.strings.pref_cast_playback),
            preferenceItems = listOf(
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.castContinueSameEpisode(),
                    title = stringResource(TLMR.strings.pref_cast_continue_same_episode),
                    subtitle = stringResource(TLMR.strings.pref_cast_continue_same_episode_summary),
                    enabled = castEnabled,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.castRetryOtherServer(),
                    title = stringResource(TLMR.strings.pref_cast_retry_other_server),
                    subtitle = stringResource(TLMR.strings.pref_cast_retry_other_server_summary),
                    enabled = castEnabled,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.castSkipAv1Videos(),
                    title = stringResource(TLMR.strings.pref_cast_skip_av1_videos),
                    subtitle = stringResource(TLMR.strings.pref_cast_skip_av1_videos_summary),
                    enabled = castEnabled,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.castRememberSpeed(),
                    title = stringResource(TLMR.strings.pref_cast_remember_speed),
                    subtitle = stringResource(TLMR.strings.pref_cast_remember_speed_summary),
                    enabled = castEnabled,
                ),
            ),
        )
    }

    @Composable
    private fun getConnectionGroup(playerPreferences: PlayerPreferences): Preference.PreferenceGroup {
        val context = LocalContext.current
        val castEnabled by playerPreferences.enableCast().collectAsState()
        return Preference.PreferenceGroup(
            title = stringResource(TLMR.strings.pref_cast_connection),
            preferenceItems = listOf(
                Preference.PreferenceItem.ListPreference(
                    preference = playerPreferences.castBackend(),
                    entries = persistentMapOf(
                        CastBackend.AUTO to stringResource(TLMR.strings.cast_backend_auto),
                        CastBackend.GOOGLE_CAST to stringResource(TLMR.strings.cast_backend_google),
                        CastBackend.DIRECT to stringResource(TLMR.strings.cast_backend_direct),
                    ),
                    title = stringResource(TLMR.strings.pref_cast_backend),
                    subtitle = "%s\n" + stringResource(TLMR.strings.pref_cast_backend_summary),
                    enabled = castEnabled,
                    dialogMessage = stringResource(TLMR.strings.pref_cast_backend_switch_notice),
                    onValueChanged = {
                        disconnectCast(context)
                        true
                    },
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.googleCastCustomPicker(),
                    title = stringResource(TLMR.strings.pref_google_cast_custom_picker),
                    subtitle = stringResource(TLMR.strings.pref_google_cast_custom_picker_summary),
                    enabled = castEnabled,
                ),
            ),
        )
    }

    @Composable
    private fun getCastServerGroup(
        context: Context,
        localHttpServerHolder: LocalHttpServerHolder,
    ): Preference.PreferenceGroup {
        val running by LocalHttpServerService.running.collectAsState()
        val port by localHttpServerHolder.port().collectAsState()
        return Preference.PreferenceGroup(
            title = stringResource(TLMR.strings.pref_category_castserver),
            preferenceItems = persistentListOf(
                Preference.PreferenceItem.TextPreference(
                    title = stringResource(TLMR.strings.pref_cast_server_status),
                    subtitle = if (running) {
                        stringResource(TLMR.strings.pref_cast_server_running, port)
                    } else {
                        stringResource(TLMR.strings.pref_cast_server_stopped)
                    },
                    onClick = {
                        if (running) LocalHttpServerService.stop(context) else LocalHttpServerService.start(context)
                    },
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = localHttpServerHolder.autoStop(),
                    title = stringResource(TLMR.strings.pref_cast_server_auto_stop),
                    subtitle = stringResource(TLMR.strings.pref_cast_server_auto_stop_summary),
                ),
                Preference.PreferenceItem.EditTextPreference(
                    preference = localHttpServerHolder.port(),
                    title = stringResource(TLMR.strings.pref_cast_server_port),
                    onValueChanged = {
                        try {
                            Integer.parseInt(it)
                            LocalHttpServerService.stop(context)
                            true
                        } catch (e: Exception) {
                            false
                        }
                    },
                ),
            ),
        )
    }
}
