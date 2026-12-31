package eu.kanade.presentation.more.settings.screen.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.screen.SearchableSettings
import eu.kanade.tachiyomi.ui.player.cast.CastControls
import eu.kanade.tachiyomi.ui.player.cast.CastSendMode
import eu.kanade.tachiyomi.ui.player.settings.PlayerPreferences
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.serialization.Serializable
import mihon.app.di.appGraph
import mihon.core.navigation.LocalNavigator
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

@Serializable
data object PlayerSettingsCastScreen : SearchableSettings {

    @ReadOnlyComposable
    @Composable
    override fun getTitleRes() = TLMR.strings.pref_player_casting

    @Composable
    override fun getPreferences(): List<Preference> {
        val context = LocalContext.current
        val navigator = LocalNavigator.current
        val playerPreferences = remember(context) { context.appGraph.playerPreferences }

        return listOf(
            getCastGroup(playerPreferences = playerPreferences),
            getQueueGroup(playerPreferences = playerPreferences),
            Preference.PreferenceGroup(
                title = stringResource(MR.strings.label_more),
                preferenceItems = listOf(
                    Preference.PreferenceItem.TextPreference(
                        title = stringResource(TLMR.strings.pref_cast_more),
                        subtitle = stringResource(TLMR.strings.pref_cast_more_summary),
                        onClick = { navigator.push(PlayerSettingsCastMoreScreen) },
                    ),
                ),
            ),
        )
    }

    @Composable
    private fun getCastGroup(playerPreferences: PlayerPreferences): Preference.PreferenceGroup {
        val enableCast = playerPreferences.enableCast()
        val castEnabled by enableCast.collectAsState()
        return Preference.PreferenceGroup(
            title = stringResource(TLMR.strings.pref_player_casting),
            preferenceItems = listOf(
                Preference.PreferenceItem.SwitchPreference(
                    preference = enableCast,
                    title = stringResource(TLMR.strings.pref_enable_cast),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.enableDlnaCast(),
                    title = stringResource(TLMR.strings.pref_enable_dlna_cast),
                    subtitle = stringResource(TLMR.strings.pref_enable_dlna_cast_summary),
                    enabled = castEnabled,
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = playerPreferences.castControls(),
                    entries = persistentMapOf(
                        CastControls.MINI_PLAYER to stringResource(TLMR.strings.cast_controls_mini_player),
                        CastControls.BUBBLE to stringResource(TLMR.strings.cast_controls_bubble),
                    ),
                    title = stringResource(TLMR.strings.pref_cast_controls),
                    enabled = castEnabled,
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = playerPreferences.castSendMode(),
                    entries = persistentMapOf(
                        CastSendMode.ASK to stringResource(TLMR.strings.cast_send_mode_ask),
                        CastSendMode.PLAY_NOW to stringResource(TLMR.strings.cast_send_play_now),
                        CastSendMode.ADD_TO_QUEUE to stringResource(TLMR.strings.cast_send_add_to_queue),
                    ),
                    title = stringResource(TLMR.strings.pref_cast_send_mode),
                    enabled = castEnabled,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.castTappedEpisodes(),
                    title = stringResource(TLMR.strings.pref_cast_tapped_episodes),
                    subtitle = stringResource(TLMR.strings.pref_cast_tapped_episodes_summary),
                    enabled = castEnabled,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.alwaysPlayOnCast(),
                    title = stringResource(TLMR.strings.pref_always_play_on_cast),
                    subtitle = stringResource(TLMR.strings.pref_always_play_on_cast_summary),
                    enabled = castEnabled,
                ),
            ),
        )
    }

    @Composable
    private fun getQueueGroup(playerPreferences: PlayerPreferences): Preference.PreferenceGroup {
        val castEnabled by playerPreferences.enableCast().collectAsState()
        val dlnaEnabled by playerPreferences.enableDlnaCast().collectAsState()
        return Preference.PreferenceGroup(
            title = stringResource(TLMR.strings.queue),
            preferenceItems = listOf(
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.castQueueAutoplay(),
                    title = stringResource(TLMR.strings.pref_cast_queue_autoplay),
                    subtitle = stringResource(TLMR.strings.pref_cast_queue_autoplay_summary),
                    enabled = castEnabled,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.dlnaAutoplayNext(),
                    title = stringResource(TLMR.strings.pref_dlna_autoplay_next),
                    subtitle = stringResource(TLMR.strings.pref_dlna_autoplay_next_summary),
                    enabled = castEnabled && dlnaEnabled,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.castKeepQueueOnDrop(),
                    title = stringResource(TLMR.strings.pref_cast_keep_queue_on_drop),
                    subtitle = stringResource(TLMR.strings.pref_cast_keep_queue_on_drop_summary),
                    enabled = castEnabled,
                ),
            ),
        )
    }
}
