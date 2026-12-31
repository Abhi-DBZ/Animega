package eu.kanade.presentation.more.settings.screen.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.screen.SearchableSettings
import eu.kanade.presentation.more.settings.widget.LanguagesPreferenceWidget
import kotlinx.serialization.Serializable
import mihon.app.di.appGraph
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

@Serializable
data object PlayerSettingsSubtitleScreen : SearchableSettings {

    @ReadOnlyComposable
    @Composable
    override fun getTitleRes() = AYMR.strings.pref_player_subtitle

    @Composable
    override fun getPreferences(): List<Preference> {
        val context = LocalContext.current
        val subtitlePreferences = remember { context.appGraph.subtitlePreferences }

        val langPref = subtitlePreferences.preferredSubLanguages()
        val whitelist = subtitlePreferences.subtitleWhitelist()
        val blacklist = subtitlePreferences.subtitleBlacklist()
        val blackBars = subtitlePreferences.subtitleBlackBars()
        val whitelistValue by whitelist.collectAsState()
        val blacklistValue by blacklist.collectAsState()
        val notSet = stringResource(TLMR.strings.tracking_not_set)
        val languagesTitle = stringResource(AYMR.strings.pref_player_subtitle_lang)

        return listOf(
            Preference.PreferenceItem.CustomPreference(title = languagesTitle) {
                LanguagesPreferenceWidget(preference = langPref, title = languagesTitle)
            },
            Preference.PreferenceItem.EditTextInfoPreference(
                preference = whitelist,
                dialogSubtitle = stringResource(TLMR.strings.pref_subtitle_prefer_named_info),
                title = stringResource(TLMR.strings.pref_subtitle_prefer_named),
                subtitle = if (whitelistValue.isBlank()) notSet else "%s",
            ),
            Preference.PreferenceItem.EditTextInfoPreference(
                preference = blacklist,
                dialogSubtitle = stringResource(TLMR.strings.pref_subtitle_never_named_info),
                title = stringResource(TLMR.strings.pref_subtitle_never_named),
                subtitle = if (blacklistValue.isBlank()) notSet else "%s",
            ),
            Preference.PreferenceItem.SwitchPreference(
                preference = blackBars,
                title = stringResource(AYMR.strings.pref_player_subtitle_black_bars),
                subtitle = stringResource(AYMR.strings.pref_player_subtitle_black_bars_summary),
            ),
        )
    }
}
