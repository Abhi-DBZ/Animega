package eu.kanade.presentation.more.settings.screen.reader

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.screen.SearchableSettings
import eu.kanade.tachiyomi.ui.reader.setting.ReaderBottomButton
import eu.kanade.tachiyomi.ui.reader.setting.ReaderPreferences
import eu.kanade.tachiyomi.ui.reader.setting.ReadingMode
import kotlinx.serialization.Serializable
import mihon.app.di.appGraph
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

/** How the reader is controlled and what is in its menu. */
@Serializable
data object SettingsReaderControlsScreen : SearchableSettings {

    @ReadOnlyComposable
    @Composable
    override fun getTitleRes() = TLMR.strings.pref_reader_controls

    @Composable
    override fun getPreferences(): List<Preference> {
        val context = LocalContext.current
        val readerPreferences = remember { context.appGraph.readerPreferences }

        return listOf(
            getTouchGroup(readerPreferences = readerPreferences),
            getMenuGroup(readerPreferences = readerPreferences),
            Preference.PreferenceGroup(
                title = stringResource(TLMR.strings.pref_reader_on_start),
                preferenceItems = listOf(
                    Preference.PreferenceItem.SwitchPreference(
                        preference = readerPreferences.showReadingMode,
                        title = stringResource(MR.strings.pref_show_reading_mode),
                        subtitle = stringResource(MR.strings.pref_show_reading_mode_summary),
                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        preference = readerPreferences.showNavigationOverlayOnStart,
                        title = stringResource(MR.strings.pref_show_navigation_mode),
                        subtitle = stringResource(MR.strings.pref_show_navigation_mode_summary),
                    ),
                ),
            ),
            Preference.PreferenceGroup(
                title = stringResource(TLMR.strings.pref_reader_saved_pages),
                preferenceItems = listOf(
                    Preference.PreferenceItem.SwitchPreference(
                        preference = readerPreferences.folderPerManga,
                        title = stringResource(MR.strings.pref_create_folder_per_manga),
                        subtitle = stringResource(MR.strings.pref_create_folder_per_manga_summary),
                    ),
                ),
            ),
        )
    }

    @Composable
    private fun getTouchGroup(readerPreferences: ReaderPreferences): Preference.PreferenceGroup {
        val readWithVolumeKeysPref = readerPreferences.readWithVolumeKeys
        val readWithVolumeKeys by readWithVolumeKeysPref.collectAsState()

        return Preference.PreferenceGroup(
            title = stringResource(TLMR.strings.pref_reader_touch_keys),
            preferenceItems = listOf(
                Preference.PreferenceItem.SwitchPreference(
                    preference = readerPreferences.readWithLongTap,
                    title = stringResource(MR.strings.pref_read_with_long_tap),
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = readerPreferences.doubleTapAnimSpeed,
                    entries = mapOf(
                        1 to stringResource(MR.strings.double_tap_anim_speed_0),
                        500 to stringResource(MR.strings.double_tap_anim_speed_normal),
                        250 to stringResource(MR.strings.double_tap_anim_speed_fast),
                    ),
                    title = stringResource(MR.strings.pref_double_tap_anim_speed),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = readWithVolumeKeysPref,
                    title = stringResource(MR.strings.pref_read_with_volume_keys),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = readerPreferences.readWithVolumeKeysInverted,
                    title = stringResource(MR.strings.pref_read_with_volume_keys_inverted),
                    enabled = readWithVolumeKeys,
                ),
            ),
        )
    }

    @Composable
    private fun getMenuGroup(readerPreferences: ReaderPreferences): Preference.PreferenceGroup {
        val verticalNavigator by readerPreferences.verticalNavigator.collectAsState()
        val verticalNavigatorHeightPref = readerPreferences.verticalNavigatorHeight
        val verticalNavigatorHeight by verticalNavigatorHeightPref.collectAsState()

        return Preference.PreferenceGroup(
            title = stringResource(MR.strings.action_menu),
            preferenceItems = listOf(
                Preference.PreferenceItem.MultiSelectListPreference(
                    preference = readerPreferences.readerBottomButtons,
                    title = stringResource(TLMR.strings.reader_bottom_buttons),
                    subtitle = stringResource(TLMR.strings.reader_bottom_buttons_summary),
                    entries = ReaderBottomButton.entries
                        .associate { it.value to stringResource(it.stringRes) }.toMap(),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = readerPreferences.showAutoScrollBar,
                    title = stringResource(TLMR.strings.pref_show_auto_scroll_bar),
                    subtitle = stringResource(TLMR.strings.pref_show_auto_scroll_bar_summary),
                ),
                Preference.PreferenceItem.MultiSelectListPreference(
                    preference = readerPreferences.verticalNavigator,
                    entries = ReadingMode.entries.filter { it != ReadingMode.DEFAULT }
                        .associate { it to stringResource(it.stringRes) },
                    title = stringResource(MR.strings.pref_vertical_navigator),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = readerPreferences.verticalNavigatorOnLeft,
                    title = stringResource(MR.strings.pref_webtoon_vertical_navigator_on_left),
                    enabled = verticalNavigator.isNotEmpty(),
                ),
                Preference.PreferenceItem.SliderPreference(
                    value = verticalNavigatorHeight,
                    valueRange = 65..100,
                    steps = 6,
                    title = stringResource(MR.strings.pref_vertical_navigator_height),
                    onValueChanged = {
                        verticalNavigatorHeightPref.set(it)
                        true
                    },
                    enabled = verticalNavigator.isNotEmpty(),
                ),
            ),
        )
    }
}
