package eu.kanade.presentation.more.settings.screen.reader

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.screen.SearchableSettings
import eu.kanade.tachiyomi.ui.reader.setting.ReaderPreferences
import kotlinx.serialization.Serializable
import mihon.app.di.appGraph
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

/** The options for screens made of electronic ink. */
@Serializable
data object SettingsReaderEInkScreen : SearchableSettings {

    @ReadOnlyComposable
    @Composable
    override fun getTitleRes() = TLMR.strings.pref_reader_eink

    @Composable
    override fun getPreferences(): List<Preference> {
        val context = LocalContext.current
        val readerPreferences = remember { context.appGraph.readerPreferences }
        val flashPageState by readerPreferences.flashOnPageChange.collectAsState()

        val flashMillisPref = readerPreferences.flashDurationMillis
        val flashMillis by flashMillisPref.collectAsState()

        val flashIntervalPref = readerPreferences.flashPageInterval
        val flashInterval by flashIntervalPref.collectAsState()

        val flashColorPref = readerPreferences.flashColor

        return listOf(
            Preference.PreferenceItem.SwitchPreference(
                preference = readerPreferences.flashOnPageChange,
                title = stringResource(MR.strings.pref_flash_page),
                subtitle = stringResource(MR.strings.pref_flash_page_summ),
            ),
            Preference.PreferenceItem.SliderPreference(
                value = flashMillis / ReaderPreferences.MILLI_CONVERSION,
                valueRange = 1..15,
                title = stringResource(MR.strings.pref_flash_duration),
                subtitle = stringResource(MR.strings.pref_flash_duration_summary, flashMillis),
                enabled = flashPageState,
                onValueChanged = {
                    flashMillisPref.set(it * ReaderPreferences.MILLI_CONVERSION)
                    true
                },
            ),
            Preference.PreferenceItem.SliderPreference(
                value = flashInterval,
                valueRange = 1..10,
                title = stringResource(MR.strings.pref_flash_page_interval),
                subtitle = pluralStringResource(MR.plurals.pref_pages, flashInterval, flashInterval),
                enabled = flashPageState,
                onValueChanged = {
                    flashIntervalPref.set(it)
                    true
                },
            ),
            Preference.PreferenceItem.ListPreference(
                preference = flashColorPref,
                entries = mapOf(
                    ReaderPreferences.FlashColor.BLACK to stringResource(MR.strings.pref_flash_style_black),
                    ReaderPreferences.FlashColor.WHITE to stringResource(MR.strings.pref_flash_style_white),
                    ReaderPreferences.FlashColor.WHITE_BLACK
                        to stringResource(MR.strings.pref_flash_style_white_black),
                ),
                title = stringResource(MR.strings.pref_flash_with),
                enabled = flashPageState,
            ),
        )
    }
}
