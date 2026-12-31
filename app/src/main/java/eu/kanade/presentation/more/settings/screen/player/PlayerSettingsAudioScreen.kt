package eu.kanade.presentation.more.settings.screen.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.screen.SearchableSettings
import eu.kanade.presentation.more.settings.widget.LanguagesPreferenceWidget
import eu.kanade.tachiyomi.ui.player.settings.AudioChannels
import eu.kanade.tachiyomi.ui.player.settings.DefaultAudioLanguage
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.serialization.Serializable
import mihon.app.di.appGraph
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

@Serializable
data object PlayerSettingsAudioScreen : SearchableSettings {

    @ReadOnlyComposable
    @Composable
    override fun getTitleRes() = AYMR.strings.pref_player_audio

    @Composable
    override fun getPreferences(): List<Preference> {
        val context = LocalContext.current
        val audioPreferences = remember { context.appGraph.audioPreferences }

        val defaultAudioLanguage = audioPreferences.defaultAudioLanguage()
        val prefLangs = audioPreferences.preferredAudioLanguages()
        val pitchCorrection = audioPreferences.enablePitchCorrection()
        val audioChannels = audioPreferences.audioChannels()
        val boostCapPref = audioPreferences.volumeBoostCap()
        val boostCap by boostCapPref.collectAsState()

        val languagesTitle = stringResource(AYMR.strings.pref_player_audio_lang)

        return listOf(
            Preference.PreferenceItem.ListPreference(
                preference = defaultAudioLanguage,
                entries = DefaultAudioLanguage.entries.associateWith {
                    stringResource(it.titleRes)
                }.toImmutableMap(),
                title = stringResource(TLMR.strings.pref_player_audio_default_language),
                subtitleProvider = { value, entries ->
                    "${entries[value]}\n${stringResource(TLMR.strings.pref_player_audio_default_language_summary)}"
                },
            ),
            Preference.PreferenceItem.CustomPreference(title = languagesTitle) {
                LanguagesPreferenceWidget(preference = prefLangs, title = languagesTitle)
            },
            Preference.PreferenceItem.SwitchPreference(
                preference = pitchCorrection,
                title = stringResource(AYMR.strings.pref_player_audio_pitch_correction),
                subtitle = stringResource(AYMR.strings.pref_player_audio_pitch_correction_summary),
            ),
            Preference.PreferenceItem.ListPreference(
                preference = audioChannels,
                entries = AudioChannels.entries.associateWith {
                    stringResource(it.titleRes)
                }.toImmutableMap(),
                title = stringResource(AYMR.strings.pref_player_audio_channels),
            ),
            Preference.PreferenceItem.SliderPreference(
                value = boostCap,
                valueRange = 0..200,
                title = stringResource(AYMR.strings.pref_player_audio_boost_cap),
                subtitle = if (boostCap == 0) stringResource(MR.strings.disabled) else boostCap.toString(),
                onValueChanged = {
                    boostCapPref.set(it)
                    true
                },
            ),
        )
    }
}
