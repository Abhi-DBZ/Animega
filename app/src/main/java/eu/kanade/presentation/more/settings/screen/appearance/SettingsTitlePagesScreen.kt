package eu.kanade.presentation.more.settings.screen.appearance

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.screen.SearchableSettings
import kotlinx.serialization.Serializable
import mihon.app.di.appGraph
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

/** The smaller options for the pages of anime and manga. */
@Serializable
data object SettingsTitlePagesScreen : SearchableSettings {

    @ReadOnlyComposable
    @Composable
    override fun getTitleRes() = TLMR.strings.pref_title_pages_more

    @Composable
    override fun getPreferences(): List<Preference> {
        val context = LocalContext.current
        val uiPreferences = remember(context) { context.appGraph.uiPreferences }
        val sourcePreferences = remember(context) { context.appGraph.sourcePreferences }
        val hasSuggestions by sourcePreferences.relatedAnimes.collectAsState()
        val expandsSuggestions by uiPreferences.expandRelatedAnimes.collectAsState()

        return listOf(
            Preference.PreferenceGroup(
                title = stringResource(TLMR.strings.pref_title_pages_content),
                preferenceItems = listOf(
                    Preference.PreferenceItem.SwitchPreference(
                        preference = uiPreferences.showCast,
                        title = stringResource(TLMR.strings.pref_show_cast),
                        subtitle = stringResource(TLMR.strings.pref_show_cast_summary),
                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        preference = uiPreferences.showEpisodeTimestamps,
                        title = stringResource(TLMR.strings.pref_show_episode_timestamp),
                        subtitle = stringResource(TLMR.strings.pref_timestamp_wrong_dates),
                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        preference = uiPreferences.showChapterTimestamps,
                        title = stringResource(TLMR.strings.pref_show_chapter_timestamp),
                        subtitle = stringResource(TLMR.strings.pref_timestamp_wrong_dates),
                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        preference = uiPreferences.imagesInDescription,
                        title = stringResource(MR.strings.pref_display_images_description),
                    ),
                ),
            ),
            Preference.PreferenceGroup(
                title = stringResource(TLMR.strings.pref_source_related_animes),
                preferenceItems = listOf(
                    Preference.PreferenceItem.SwitchPreference(
                        preference = uiPreferences.expandRelatedAnimes,
                        title = stringResource(TLMR.strings.pref_expand_related_animes),
                        subtitle = stringResource(TLMR.strings.pref_expand_related_animes_summary),
                        enabled = hasSuggestions,
                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        preference = uiPreferences.relatedAnimesInOverflow,
                        title = stringResource(TLMR.strings.put_related_animes_in_overflow),
                        subtitle = stringResource(TLMR.strings.put_related_animes_in_overflow_summary),
                        enabled = !expandsSuggestions,
                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        preference = uiPreferences.showHomeOnRelatedAnimes,
                        title = stringResource(TLMR.strings.pref_show_home_on_related_animes),
                        subtitle = stringResource(TLMR.strings.pref_show_home_on_related_animes_summary),
                        enabled = hasSuggestions,
                    ),
                ),
            ),
        )
    }
}
