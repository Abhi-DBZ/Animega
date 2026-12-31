package eu.kanade.presentation.more.settings.screen

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.screen.reader.SettingsReaderControlsScreen
import eu.kanade.presentation.more.settings.screen.reader.SettingsReaderEInkScreen
import eu.kanade.presentation.more.settings.screen.reader.SettingsReaderLongStripScreen
import eu.kanade.presentation.more.settings.screen.reader.SettingsReaderPagedScreen
import eu.kanade.tachiyomi.ui.reader.setting.ReaderOrientation
import eu.kanade.tachiyomi.ui.reader.setting.ReaderPreferences
import eu.kanade.tachiyomi.ui.reader.setting.ReadingMode
import kotlinx.serialization.Serializable
import mihon.app.di.appGraph
import mihon.core.navigation.LocalNavigator
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

@Serializable
data object SettingsReaderScreen : SearchableSettings {

    @ReadOnlyComposable
    @Composable
    override fun getTitleRes() = MR.strings.pref_category_reader

    @Composable
    override fun getPreferences(): List<Preference> {
        val context = LocalContext.current
        val readerPreferences = remember { context.appGraph.readerPreferences }

        return listOf(
            getReadingGroup(readerPreferences = readerPreferences),
            getDisplayGroup(readerPreferences = readerPreferences),
            getMoreGroup(),
        )
    }

    @Composable
    private fun getReadingGroup(readerPreferences: ReaderPreferences): Preference.PreferenceGroup {
        return Preference.PreferenceGroup(
            title = stringResource(MR.strings.pref_category_reading),
            preferenceItems = listOf(
                Preference.PreferenceItem.ListPreference(
                    preference = readerPreferences.defaultReadingMode,
                    entries = ReadingMode.entries.drop(1)
                        .associate { it.flagValue to stringResource(it.stringRes) }
                        .toMap(),
                    title = stringResource(MR.strings.pref_viewer_type),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = readerPreferences.detectWebtoons,
                    title = stringResource(TLMR.strings.pref_detect_webtoons),
                    subtitle = stringResource(TLMR.strings.pref_detect_webtoons_summary),
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = readerPreferences.pagesAhead,
                    entries = ReaderPreferences.PagesAhead.associateWith {
                        if (it == 0) {
                            stringResource(TLMR.strings.pages_ahead_whole_chapter)
                        } else {
                            stringResource(TLMR.strings.pages_ahead_count, it)
                        }
                    },
                    title = stringResource(TLMR.strings.pref_pages_ahead),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = readerPreferences.loadAheadOnlyOverWifi,
                    title = stringResource(MR.strings.pref_load_ahead_only_over_wifi),
                    subtitle = stringResource(MR.strings.pref_load_ahead_only_over_wifi_summary),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = readerPreferences.skipRead,
                    title = stringResource(MR.strings.pref_skip_read_chapters),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = readerPreferences.skipFiltered,
                    title = stringResource(MR.strings.pref_skip_filtered_chapters),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = readerPreferences.skipDupe,
                    title = stringResource(MR.strings.pref_skip_dupe_chapters),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = readerPreferences.alwaysShowChapterTransition,
                    title = stringResource(MR.strings.pref_always_show_chapter_transition),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = readerPreferences.preserveReadingPosition,
                    title = stringResource(AYMR.strings.pref_preserve_reading_position),
                ),
            ),
        )
    }

    @Composable
    private fun getDisplayGroup(readerPreferences: ReaderPreferences): Preference.PreferenceGroup {
        val fullscreen by readerPreferences.fullscreen.collectAsState()
        return Preference.PreferenceGroup(
            title = stringResource(MR.strings.pref_category_display),
            preferenceItems = listOf(
                Preference.PreferenceItem.ListPreference(
                    preference = readerPreferences.readerTheme,
                    entries = mapOf(
                        1 to stringResource(MR.strings.black_background),
                        2 to stringResource(MR.strings.gray_background),
                        0 to stringResource(MR.strings.white_background),
                        3 to stringResource(MR.strings.automatic_background),
                    ),
                    title = stringResource(MR.strings.pref_reader_theme),
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = readerPreferences.defaultOrientationType,
                    entries = ReaderOrientation.entries.drop(1)
                        .associate { it.flagValue to stringResource(it.stringRes) }
                        .toMap(),
                    title = stringResource(MR.strings.pref_rotation_type),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = readerPreferences.fullscreen,
                    title = stringResource(MR.strings.pref_fullscreen),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = readerPreferences.drawUnderCutout,
                    title = stringResource(MR.strings.pref_cutout_short),
                    enabled = fullscreen &&
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
                        LocalView.current.rootWindowInsets?.displayCutout != null, // has cutout
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = readerPreferences.keepScreenOn,
                    title = stringResource(MR.strings.pref_keep_screen_on),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = readerPreferences.showPageNumber,
                    title = stringResource(MR.strings.pref_show_page_number),
                ),
            ),
        )
    }

    @Composable
    private fun getMoreGroup(): Preference.PreferenceGroup {
        val navigator = LocalNavigator.current
        return Preference.PreferenceGroup(
            title = stringResource(MR.strings.label_more),
            preferenceItems = listOf(
                Preference.PreferenceItem.TextPreference(
                    title = stringResource(MR.strings.pager_viewer),
                    subtitle = stringResource(TLMR.strings.pref_reader_paged_summary),
                    onClick = { navigator.push(SettingsReaderPagedScreen) },
                ),
                Preference.PreferenceItem.TextPreference(
                    title = stringResource(MR.strings.webtoon_viewer),
                    subtitle = stringResource(TLMR.strings.pref_reader_long_strip_summary),
                    onClick = { navigator.push(SettingsReaderLongStripScreen) },
                ),
                Preference.PreferenceItem.TextPreference(
                    title = stringResource(TLMR.strings.pref_reader_controls),
                    subtitle = stringResource(TLMR.strings.pref_reader_controls_summary),
                    onClick = { navigator.push(SettingsReaderControlsScreen) },
                ),
                Preference.PreferenceItem.TextPreference(
                    title = stringResource(TLMR.strings.pref_reader_eink),
                    subtitle = stringResource(TLMR.strings.pref_reader_eink_summary),
                    onClick = { navigator.push(SettingsReaderEInkScreen) },
                ),
            ),
        )
    }
}
