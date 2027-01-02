package eu.kanade.presentation.more.settings.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import eu.kanade.presentation.category.visualName
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.screen.downloads.SettingsAutoDownloadScreen
import eu.kanade.presentation.more.settings.screen.downloads.SettingsDownloadConversionScreen
import eu.kanade.presentation.more.settings.screen.downloads.SettingsDownloadServersScreen
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadJob
import kotlinx.serialization.Serializable
import mihon.app.di.appGraph
import mihon.core.navigation.LocalNavigator
import tachiyomi.domain.category.model.Category
import tachiyomi.domain.download.service.DownloadPreferences
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.OutlinedNumericChooser
import tachiyomi.presentation.core.components.TextButton
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

@Serializable
data object SettingsDownloadScreen : SearchableSettings {

    @ReadOnlyComposable
    @Composable
    override fun getTitleRes() = MR.strings.pref_category_downloads

    @Composable
    override fun getPreferences(): List<Preference> {
        val context = LocalContext.current
        val getMangaCategories = remember { context.appGraph.getMangaCategories }
        val allMangaCategories by getMangaCategories.subscribe().collectAsState(initial = emptyList())
        val getAnimeCategories = remember { context.appGraph.getAnimeCategories }
        val allAnimeCategories by getAnimeCategories.subscribe().collectAsState(initial = emptyList())
        val downloadPreferences = remember { context.appGraph.downloadPreferences }

        return listOf(
            getGeneralGroup(downloadPreferences = downloadPreferences),
            getAutoDownloadGroup(downloadPreferences = downloadPreferences),
            getDeleteChaptersGroup(
                downloadPreferences = downloadPreferences,
                animeCategories = allAnimeCategories.toList(),
                mangaCategories = allMangaCategories.toList(),
            ),
            getMoreGroup(),
        )
    }

    @Composable
    private fun getGeneralGroup(downloadPreferences: DownloadPreferences): Preference.PreferenceGroup {
        val context = LocalContext.current
        val speedLimit by downloadPreferences.downloadSpeedLimit.collectAsState()
        val parallelAnySource by downloadPreferences.parallelDownloadsAnySource.collectAsState()
        var currentSpeedLimit by remember { mutableIntStateOf(speedLimit) }
        var showDownloadLimitDialog by rememberSaveable { mutableStateOf(false) }
        if (showDownloadLimitDialog) {
            DownloadLimitDialog(
                initialValue = currentSpeedLimit,
                onDismissRequest = { showDownloadLimitDialog = false },
                onValueChanged = {
                    currentSpeedLimit = it
                },
                onConfirm = {
                    downloadPreferences.downloadSpeedLimit.set(currentSpeedLimit)
                    showDownloadLimitDialog = false
                },
            )
        }

        return Preference.PreferenceGroup(
            title = stringResource(MR.strings.pref_category_general),
            preferenceItems = listOf(
                Preference.PreferenceItem.SwitchPreference(
                    preference = downloadPreferences.downloadOnlyOverWifi,
                    title = stringResource(MR.strings.connected_to_wifi),
                    onValueChanged = {
                        // Post to event looper to allow the preference to be updated.
                        ContextCompat.getMainExecutor(context).execute { AnimeDownloadJob.retryHeld(context) }
                        true
                    },
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = downloadPreferences.askForVideo,
                    title = stringResource(TLMR.strings.pref_download_ask_for_video),
                    subtitle = stringResource(TLMR.strings.pref_download_ask_for_video_summary),
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = downloadPreferences.numberOfDownloads,
                    entries = (1..5).associateWith { it.toString() }.toMap(),
                    title = stringResource(AYMR.strings.pref_download_slots),
                    subtitleProvider = { value, _ ->
                        val summary = if (parallelAnySource) {
                            TLMR.plurals.pref_download_slots_any_source_summary
                        } else {
                            TLMR.plurals.pref_download_slots_per_source_summary
                        }
                        pluralStringResource(summary, value, value)
                    },
                ),
                Preference.PreferenceItem.TextPreference(
                    title = stringResource(AYMR.strings.download_speed_limit),
                    subtitle = if (speedLimit == 0) {
                        stringResource(MR.strings.off)
                    } else {
                        "$speedLimit KiB/s"
                    },
                    onClick = { showDownloadLimitDialog = true },
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = downloadPreferences.saveChaptersAsCBZ,
                    title = stringResource(MR.strings.save_chapter_as_cbz),
                ),
            ),
        )
    }

    @Composable
    private fun getAutoDownloadGroup(downloadPreferences: DownloadPreferences): Preference.PreferenceGroup {
        val navigator = LocalNavigator.current
        val downloadNewEpisodesPref = downloadPreferences.downloadNewEpisodes
        val downloadNewChaptersPref = downloadPreferences.downloadNewChapters

        return Preference.PreferenceGroup(
            title = stringResource(MR.strings.pref_category_auto_download),
            preferenceItems = listOf(
                Preference.PreferenceItem.SwitchPreference(
                    preference = downloadNewEpisodesPref,
                    title = stringResource(AYMR.strings.pref_download_new_episodes),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = downloadNewChaptersPref,
                    title = stringResource(MR.strings.pref_download_new),
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = downloadPreferences.autoDownloadWhileWatching,
                    entries = listOf(0, 2, 3, 5, 10)
                        .associateWith {
                            if (it == 0) {
                                stringResource(MR.strings.disabled)
                            } else {
                                pluralStringResource(AYMR.plurals.next_unseen_episodes, count = it, it)
                            }
                        }
                        .toMap(),
                    title = stringResource(AYMR.strings.auto_download_while_watching),
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = downloadPreferences.autoDownloadWhileReading,
                    entries = listOf(0, 2, 3, 5, 10)
                        .associateWith {
                            if (it == 0) {
                                stringResource(MR.strings.disabled)
                            } else {
                                pluralStringResource(MR.plurals.next_unread_chapters, count = it, it)
                            }
                        }
                        .toMap(),
                    title = stringResource(MR.strings.auto_download_while_reading),
                ),
                Preference.PreferenceItem.InfoPreference(
                    stringResource(AYMR.strings.download_ahead_info),
                ),
                Preference.PreferenceItem.TextPreference(
                    title = stringResource(TLMR.strings.pref_auto_download_more),
                    subtitle = stringResource(TLMR.strings.pref_auto_download_more_summary),
                    onClick = { navigator.push(SettingsAutoDownloadScreen) },
                ),
            ),
        )
    }

    @Composable
    private fun getDeleteChaptersGroup(
        downloadPreferences: DownloadPreferences,
        animeCategories: List<Category>,
        mangaCategories: List<Category>,
    ): Preference.PreferenceGroup {
        return Preference.PreferenceGroup(
            title = stringResource(AYMR.strings.pref_category_delete_chapters),
            preferenceItems = listOf(
                Preference.PreferenceItem.SwitchPreference(
                    preference = downloadPreferences.removeAfterMarkedAsRead,
                    title = stringResource(AYMR.strings.pref_remove_after_marked_as_read),
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = downloadPreferences.removeAfterReadSlots,
                    entries = mapOf(
                        -1 to stringResource(MR.strings.disabled),
                        0 to stringResource(MR.strings.last_read_chapter),
                        1 to stringResource(MR.strings.second_to_last),
                        2 to stringResource(MR.strings.third_to_last),
                        3 to stringResource(MR.strings.fourth_to_last),
                        4 to stringResource(MR.strings.fifth_to_last),
                    ),
                    title = stringResource(AYMR.strings.pref_remove_after_read),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = downloadPreferences.removeBookmarkedChapters,
                    title = stringResource(AYMR.strings.pref_remove_bookmarked_chapters),
                ),
                getExcludedAnimeCategoriesPreference(
                    downloadPreferences = downloadPreferences,
                    categories = { animeCategories },
                ),
                getExcludedCategoriesPreference(
                    downloadPreferences = downloadPreferences,
                    categories = { mangaCategories },
                ),
            ),
        )
    }

    @Composable
    private fun getExcludedCategoriesPreference(
        downloadPreferences: DownloadPreferences,
        categories: () -> List<Category>,
    ): Preference.PreferenceItem.MultiSelectListPreference<String> {
        return Preference.PreferenceItem.MultiSelectListPreference(
            preference = downloadPreferences.removeExcludeCategories,
            entries = categories()
                .associate { it.id.toString() to it.visualName }
                .toMap(),
            title = stringResource(AYMR.strings.pref_remove_exclude_categories_manga),
        )
    }

    @Composable
    private fun getExcludedAnimeCategoriesPreference(
        downloadPreferences: DownloadPreferences,
        categories: () -> List<Category>,
    ): Preference.PreferenceItem.MultiSelectListPreference<String> {
        return Preference.PreferenceItem.MultiSelectListPreference(
            preference = downloadPreferences.removeExcludeAnimeCategories,
            entries = categories()
                .associate { it.id.toString() to it.visualName }
                .toMap(),
            title = stringResource(AYMR.strings.pref_remove_exclude_categories_anime),
        )
    }

    @Composable
    private fun getMoreGroup(): Preference.PreferenceGroup {
        val navigator = LocalNavigator.current
        return Preference.PreferenceGroup(
            title = stringResource(MR.strings.label_more),
            preferenceItems = listOf(
                Preference.PreferenceItem.TextPreference(
                    title = stringResource(TLMR.strings.pref_category_download_conversion),
                    subtitle = stringResource(TLMR.strings.pref_download_conversion_summary),
                    onClick = { navigator.push(SettingsDownloadConversionScreen) },
                ),
                Preference.PreferenceItem.TextPreference(
                    title = stringResource(TLMR.strings.pref_download_servers_files),
                    subtitle = stringResource(TLMR.strings.pref_download_servers_files_summary),
                    onClick = { navigator.push(SettingsDownloadServersScreen) },
                ),
            ),
        )
    }

    @Composable
    private fun DownloadLimitDialog(
        initialValue: Int,
        onDismissRequest: () -> Unit,
        onValueChanged: (newValue: Int) -> Unit,
        onConfirm: () -> Unit,
    ) {
        AlertDialog(
            onDismissRequest = onDismissRequest,
            title = { Text(stringResource(AYMR.strings.download_speed_limit)) },
            text = {
                Column {
                    Row(
                        modifier = Modifier
                            .padding(bottom = MaterialTheme.padding.medium)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        OutlinedNumericChooser(
                            label = stringResource(AYMR.strings.download_speed_limit),
                            placeholder = "0",
                            suffix = "KiB/s",
                            value = initialValue,
                            step = 100,
                            min = 0,
                            onValueChanged = onValueChanged,
                        )
                    }
                    Text(text = stringResource(AYMR.strings.download_speed_limit_hint))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissRequest) {
                    Text(text = stringResource(MR.strings.action_cancel))
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onConfirm()
                    },
                ) {
                    Text(text = stringResource(MR.strings.action_ok))
                }
            },
        )
    }
}
