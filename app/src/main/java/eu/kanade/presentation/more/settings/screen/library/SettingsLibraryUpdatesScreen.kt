package eu.kanade.presentation.more.settings.screen.library

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.screen.SearchableSettings
import kotlinx.serialization.Serializable
import mihon.app.di.appGraph
import tachiyomi.domain.library.anime.model.AnimeGroupLibraryMode
import tachiyomi.domain.library.manga.model.MangaGroupLibraryMode
import tachiyomi.domain.library.service.LibraryPreferences
import tachiyomi.domain.library.service.LibraryPreferences.Companion.ENTRY_OUTSIDE_RELEASE_PERIOD
import tachiyomi.domain.library.service.LibraryPreferences.ProgressBannerStyle
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

/** The smaller options for updates of the library. */
@Serializable
data object SettingsLibraryUpdatesScreen : SearchableSettings {

    @ReadOnlyComposable
    @Composable
    override fun getTitleRes() = TLMR.strings.pref_library_update_more

    @Composable
    override fun getPreferences(): List<Preference> {
        val context = LocalContext.current
        val libraryPreferences = remember { context.appGraph.libraryPreferences }

        return listOf(
            getUpdatedTitlesGroup(libraryPreferences),
            Preference.PreferenceGroup(
                title = stringResource(AYMR.strings.pref_library_season),
                preferenceItems = listOf(
                    Preference.PreferenceItem.SwitchPreference(
                        preference = libraryPreferences.updateSeasonOnRefresh,
                        title = stringResource(AYMR.strings.pref_update_seasons_refresh),
                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        preference = libraryPreferences.updateSeasonOnLibraryUpdate,
                        title = stringResource(AYMR.strings.pref_update_seasons_update),
                    ),
                ),
            ),
            getNoticesGroup(libraryPreferences),
        )
    }

    @Composable
    private fun getUpdatedTitlesGroup(libraryPreferences: LibraryPreferences): Preference.PreferenceGroup {
        val autoUpdateRestrictions by libraryPreferences.autoUpdateMangaRestrictions.collectAsState()
        return Preference.PreferenceGroup(
            title = stringResource(TLMR.strings.pref_library_update_what),
            preferenceItems = listOf(
                Preference.PreferenceItem.ListPreference(
                    preference = libraryPreferences.groupAnimeLibraryUpdateType,
                    title = stringResource(TLMR.strings.anime_library_group_updates),
                    entries = mapOf(
                        AnimeGroupLibraryMode.GLOBAL to stringResource(
                            TLMR.strings.library_group_updates_global,
                        ),
                        AnimeGroupLibraryMode.ALL_BUT_UNGROUPED to stringResource(
                            TLMR.strings.library_group_updates_all_but_ungrouped,
                        ),
                        AnimeGroupLibraryMode.ALL to stringResource(
                            TLMR.strings.library_group_updates_all,
                        ),
                    ),
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = libraryPreferences.groupMangaLibraryUpdateType,
                    title = stringResource(TLMR.strings.manga_library_group_updates),
                    entries = mapOf(
                        MangaGroupLibraryMode.GLOBAL to stringResource(
                            TLMR.strings.library_group_updates_global,
                        ),
                        MangaGroupLibraryMode.ALL_BUT_UNGROUPED to stringResource(
                            TLMR.strings.library_group_updates_all_but_ungrouped,
                        ),
                        MangaGroupLibraryMode.ALL to stringResource(
                            TLMR.strings.library_group_updates_all,
                        ),
                    ),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = libraryPreferences.autoUpdateMetadata,
                    title = stringResource(MR.strings.pref_library_update_refresh_metadata),
                    subtitle = stringResource(MR.strings.pref_library_update_refresh_metadata_summary),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = libraryPreferences.useTrackerAiringTime,
                    title = stringResource(TLMR.strings.pref_use_tracker_airing_time),
                    subtitle = stringResource(TLMR.strings.pref_use_tracker_airing_time_summary),
                    enabled = ENTRY_OUTSIDE_RELEASE_PERIOD in autoUpdateRestrictions,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = libraryPreferences.manualUpdateIgnoresReleasePeriod,
                    title = stringResource(TLMR.strings.pref_manual_update_ignores_release_period),
                    subtitle = stringResource(TLMR.strings.pref_manual_update_ignores_release_period_summary),
                    enabled = ENTRY_OUTSIDE_RELEASE_PERIOD in autoUpdateRestrictions,
                ),
            ),
        )
    }

    @Composable
    private fun getNoticesGroup(libraryPreferences: LibraryPreferences): Preference.PreferenceGroup {
        val showProgressBanner by libraryPreferences.showProgressBanner.collectAsState()
        return Preference.PreferenceGroup(
            title = stringResource(TLMR.strings.pref_library_update_notices),
            preferenceItems = listOf(
                Preference.PreferenceItem.SwitchPreference(
                    preference = libraryPreferences.showProgressBanner,
                    title = stringResource(TLMR.strings.pref_library_progress_banner),
                    subtitle = stringResource(TLMR.strings.pref_library_progress_banner_summary),
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = libraryPreferences.progressBannerStyle,
                    entries = mapOf(
                        ProgressBannerStyle.SIMPLE to stringResource(TLMR.strings.progress_banner_simple),
                        ProgressBannerStyle.DETAILED to stringResource(TLMR.strings.progress_banner_detailed),
                    ),
                    title = stringResource(TLMR.strings.pref_library_progress_banner_style),
                    enabled = showProgressBanner,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = libraryPreferences.notifySkippedUpdates,
                    title = stringResource(TLMR.strings.pref_notify_skipped_updates),
                    subtitle = stringResource(TLMR.strings.pref_notify_skipped_updates_summary),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = libraryPreferences.newShowUpdatesCount,
                    title = stringResource(AYMR.strings.pref_library_update_show_tab_badge),
                ),
            ),
        )
    }
}
