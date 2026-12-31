package eu.kanade.presentation.more.settings.screen.downloads

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.util.fastMap
import androidx.core.content.ContextCompat
import eu.kanade.presentation.category.visualName
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.screen.SearchableSettings
import eu.kanade.presentation.more.settings.screen.getCategoriesLabel
import eu.kanade.presentation.more.settings.widget.TriStateListDialog
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadJob
import kotlinx.serialization.Serializable
import mihon.app.di.appGraph
import tachiyomi.domain.category.model.Category
import tachiyomi.domain.download.service.DownloadPreferences
import tachiyomi.domain.library.service.LibraryPreferences.Companion.DEVICE_CHARGING
import tachiyomi.domain.library.service.LibraryPreferences.Companion.DEVICE_NETWORK_NOT_METERED
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

/** Which new episodes and chapters are downloaded, and when. */
@Serializable
data object SettingsAutoDownloadScreen : SearchableSettings {

    @ReadOnlyComposable
    @Composable
    override fun getTitleRes() = TLMR.strings.pref_auto_download_more

    @Composable
    override fun getPreferences(): List<Preference> {
        val context = LocalContext.current
        val getAnimeCategories = remember { context.appGraph.getAnimeCategories }
        val allAnimeCategories by getAnimeCategories.subscribe().collectAsState(initial = emptyList())
        val getMangaCategories = remember { context.appGraph.getMangaCategories }
        val allMangaCategories by getMangaCategories.subscribe().collectAsState(initial = emptyList())
        val downloadPreferences = remember { context.appGraph.downloadPreferences }

        return listOf(
            getEpisodesGroup(downloadPreferences, allAnimeCategories),
            getChaptersGroup(downloadPreferences, allMangaCategories),
        )
    }

    @Composable
    private fun getEpisodesGroup(
        downloadPreferences: DownloadPreferences,
        allAnimeCategories: List<Category>,
    ): Preference.PreferenceGroup {
        val context = LocalContext.current
        val downloadNewUnseenEpisodesOnlyPref = downloadPreferences.downloadNewUnseenEpisodesOnly
        val downloadNewEpisodeCategoriesPref = downloadPreferences.downloadNewEpisodeCategories
        val downloadNewEpisodeCategoriesExcludePref = downloadPreferences.downloadNewEpisodeCategoriesExclude

        val downloadNewEpisodes by downloadPreferences.downloadNewEpisodes.collectAsState()

        val includedAnime by downloadNewEpisodeCategoriesPref.collectAsState()
        val excludedAnime by downloadNewEpisodeCategoriesExcludePref.collectAsState()
        var showAnimeDialog by rememberSaveable { mutableStateOf(false) }
        if (showAnimeDialog) {
            TriStateListDialog(
                title = stringResource(AYMR.strings.anime_categories),
                message = stringResource(MR.strings.pref_download_new_categories_details),
                items = allAnimeCategories,
                initialChecked = includedAnime.mapNotNull { id -> allAnimeCategories.find { it.id.toString() == id } },
                initialInversed = excludedAnime.mapNotNull { id -> allAnimeCategories.find { it.id.toString() == id } },
                itemLabel = { it.visualName },
                onDismissRequest = { showAnimeDialog = false },
                onValueChanged = { newIncluded, newExcluded ->
                    downloadNewEpisodeCategoriesPref.set(
                        newIncluded.fastMap { it.id.toString() }.toSet(),
                    )
                    downloadNewEpisodeCategoriesExcludePref.set(
                        newExcluded.fastMap { it.id.toString() }.toSet(),
                    )
                    showAnimeDialog = false
                },
            )
        }

        return Preference.PreferenceGroup(
            title = stringResource(TLMR.strings.home_new_episodes),
            preferenceItems = listOf(
                Preference.PreferenceItem.SwitchPreference(
                    preference = downloadNewUnseenEpisodesOnlyPref,
                    title = stringResource(AYMR.strings.pref_download_new_unseen_episodes_only),
                    enabled = downloadNewEpisodes,
                ),
                Preference.PreferenceItem.TextPreference(
                    title = stringResource(AYMR.strings.anime_categories),
                    subtitle = getCategoriesLabel(
                        allCategories = allAnimeCategories,
                        included = includedAnime,
                        excluded = excludedAnime,
                    ),
                    enabled = downloadNewEpisodes,
                    onClick = { showAnimeDialog = true },
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = downloadPreferences.downloadFillermarkedItems,
                    title = stringResource(AYMR.strings.pref_download_fillermarked_items),
                ),
                // Also applies to shows set to always auto-download, so not tied to the switch
                Preference.PreferenceItem.MultiSelectListPreference(
                    preference = downloadPreferences.autoDownloadDeviceRestrictions,
                    entries = mapOf(
                        DEVICE_NETWORK_NOT_METERED to stringResource(MR.strings.network_not_metered),
                        DEVICE_CHARGING to stringResource(MR.strings.charging),
                    ),
                    title = stringResource(TLMR.strings.pref_auto_download_restrictions),
                    subtitle = stringResource(MR.strings.restrictions),
                    onValueChanged = {
                        // Post to event looper to allow the preference to be updated.
                        ContextCompat.getMainExecutor(context).execute { AnimeDownloadJob.retryHeld(context) }
                        true
                    },
                ),
                Preference.PreferenceItem.InfoPreference(
                    stringResource(TLMR.strings.pref_auto_download_restrictions_info),
                ),
            ),
        )
    }

    @Composable
    private fun getChaptersGroup(
        downloadPreferences: DownloadPreferences,
        allMangaCategories: List<Category>,
    ): Preference.PreferenceGroup {
        val downloadNewUnreadChaptersOnlyPref = downloadPreferences.downloadNewUnreadChaptersOnly
        val downloadNewChapterCategoriesPref = downloadPreferences.downloadNewChapterCategories
        val downloadNewChapterCategoriesExcludePref = downloadPreferences.downloadNewChapterCategoriesExclude

        val downloadNewChapters by downloadPreferences.downloadNewChapters.collectAsState()

        val included by downloadNewChapterCategoriesPref.collectAsState()
        val excluded by downloadNewChapterCategoriesExcludePref.collectAsState()
        var showDialog by rememberSaveable { mutableStateOf(false) }
        if (showDialog) {
            TriStateListDialog(
                title = stringResource(AYMR.strings.manga_categories),
                message = stringResource(MR.strings.pref_download_new_categories_details),
                items = allMangaCategories,
                initialChecked = included.mapNotNull { id -> allMangaCategories.find { it.id.toString() == id } },
                initialInversed = excluded.mapNotNull { id -> allMangaCategories.find { it.id.toString() == id } },
                itemLabel = { it.visualName },
                onDismissRequest = { showDialog = false },
                onValueChanged = { newIncluded, newExcluded ->
                    downloadNewChapterCategoriesPref.set(
                        newIncluded.fastMap { it.id.toString() }.toSet(),
                    )
                    downloadNewChapterCategoriesExcludePref.set(
                        newExcluded.fastMap { it.id.toString() }.toSet(),
                    )
                    showDialog = false
                },
            )
        }

        return Preference.PreferenceGroup(
            title = stringResource(TLMR.strings.home_new_chapters),
            preferenceItems = listOf(
                Preference.PreferenceItem.SwitchPreference(
                    preference = downloadNewUnreadChaptersOnlyPref,
                    title = stringResource(MR.strings.pref_download_new_unread_chapters_only),
                    enabled = downloadNewChapters,
                ),
                Preference.PreferenceItem.TextPreference(
                    title = stringResource(AYMR.strings.manga_categories),
                    subtitle = getCategoriesLabel(
                        allCategories = allMangaCategories,
                        included = included,
                        excluded = excluded,
                    ),
                    enabled = downloadNewChapters,
                    onClick = { showDialog = true },
                ),
            ),
        )
    }
}
