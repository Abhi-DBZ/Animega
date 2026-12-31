package eu.kanade.presentation.more.settings.screen.advanced

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.screen.SearchableSettings
import kotlinx.serialization.Serializable
import mihon.app.di.appGraph
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/** How titles and their files are named. */
@Serializable
data object SettingsFileNamesScreen : SearchableSettings {

    @ReadOnlyComposable
    @Composable
    override fun getTitleRes() = TLMR.strings.pref_advanced_file_names

    @Composable
    override fun getPreferences(): List<Preference> {
        val context = LocalContext.current
        val libraryPreferences = remember { context.appGraph.libraryPreferences }

        return listOf(
            Preference.PreferenceItem.SwitchPreference(
                preference = libraryPreferences.disallowNonAsciiFilenames,
                title = stringResource(MR.strings.pref_disallow_non_ascii_filenames),
                subtitle = stringResource(MR.strings.pref_disallow_non_ascii_filenames_details),
            ),
            Preference.PreferenceItem.SwitchPreference(
                preference = libraryPreferences.enableChapterNameHash,
                title = stringResource(MR.strings.pref_enable_chapter_name_hash),
                subtitle = stringResource(MR.strings.pref_enable_chapter_name_hash_details),
            ),
            Preference.PreferenceItem.SwitchPreference(
                preference = libraryPreferences.updateMangaTitles,
                title = stringResource(MR.strings.pref_update_library_manga_titles),
                subtitle = stringResource(MR.strings.pref_update_library_manga_titles_summary),
            ),
        )
    }
}
