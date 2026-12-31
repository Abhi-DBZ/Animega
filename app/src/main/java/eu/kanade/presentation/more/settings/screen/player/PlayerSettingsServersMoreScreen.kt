package eu.kanade.presentation.more.settings.screen.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.screen.SearchableSettings
import kotlinx.serialization.Serializable
import mihon.app.di.appGraph
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/** The smaller options for the servers of episodes. */
@Serializable
data object PlayerSettingsServersMoreScreen : SearchableSettings {

    @ReadOnlyComposable
    @Composable
    override fun getTitleRes() = TLMR.strings.pref_player_servers_more

    @Composable
    override fun getPreferences(): List<Preference> {
        val context = LocalContext.current
        val playerPreferences = remember(context) { context.appGraph.playerPreferences }
        val showFailure = playerPreferences.showFailedHosters()
        val showEmpty = playerPreferences.showEmptyHosters()

        return listOf(
            Preference.PreferenceItem.SwitchPreference(
                preference = showFailure,
                title = stringResource(AYMR.strings.pref_hosters_show_failure),
            ),
            Preference.PreferenceItem.SwitchPreference(
                preference = showEmpty,
                title = stringResource(AYMR.strings.pref_hosters_show_empty),
            ),
            Preference.PreferenceItem.SwitchPreference(
                preference = playerPreferences.treatEarlyEndAsError(),
                title = stringResource(TLMR.strings.pref_treat_early_end_as_error),
                subtitle = stringResource(TLMR.strings.pref_treat_early_end_as_error_summary),
            ),
            Preference.PreferenceItem.SwitchPreference(
                preference = playerPreferences.playFinishedDownload(),
                title = stringResource(TLMR.strings.pref_play_finished_download),
                subtitle = stringResource(TLMR.strings.pref_play_finished_download_summary),
            ),
        )
    }
}
