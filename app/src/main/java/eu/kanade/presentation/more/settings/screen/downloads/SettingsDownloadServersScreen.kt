package eu.kanade.presentation.more.settings.screen.downloads

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import eu.kanade.domain.base.BasePreferences
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.screen.SearchableSettings
import kotlinx.serialization.Serializable
import mihon.app.di.appGraph
import tachiyomi.domain.download.service.DownloadPreferences
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/** How downloads get their files, how those are named and what else can download them. */
@Serializable
data object SettingsDownloadServersScreen : SearchableSettings {

    @ReadOnlyComposable
    @Composable
    override fun getTitleRes() = TLMR.strings.pref_download_servers_files

    @Composable
    override fun getPreferences(): List<Preference> {
        val context = LocalContext.current
        val downloadPreferences = remember { context.appGraph.downloadPreferences }
        val basePreferences = remember { context.appGraph.basePreferences }

        return listOf(
            Preference.PreferenceGroup(
                title = stringResource(AYMR.strings.hoster_priority_servers),
                preferenceItems = listOf(
                    Preference.PreferenceItem.SwitchPreference(
                        preference = downloadPreferences.parallelDownloadsAnySource,
                        title = stringResource(TLMR.strings.pref_parallel_downloads_any_source),
                        subtitle = stringResource(TLMR.strings.pref_parallel_downloads_any_source_summary),
                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        preference = downloadPreferences.retryWithFreshLink,
                        title = stringResource(TLMR.strings.pref_download_retry_fresh_link),
                        subtitle = stringResource(TLMR.strings.pref_download_retry_fresh_link_summary),
                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        preference = downloadPreferences.tryOtherServers,
                        title = stringResource(TLMR.strings.pref_download_try_other_servers),
                        subtitle = stringResource(TLMR.strings.pref_download_try_other_servers_summary),
                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        preference = downloadPreferences.downloadReadAhead,
                        title = stringResource(TLMR.strings.pref_download_read_ahead),
                        subtitle = stringResource(TLMR.strings.pref_download_read_ahead_summary),
                    ),
                ),
            ),
            Preference.PreferenceGroup(
                title = stringResource(TLMR.strings.pref_download_files),
                preferenceItems = listOf(
                    Preference.PreferenceItem.SwitchPreference(
                        preference = downloadPreferences.includeHashInDownloadFilenames,
                        title = stringResource(MR.strings.pref_include_download_filename_hash),
                        subtitle = stringResource(MR.strings.pref_include_download_filename_hash_summary),
                    ),
                ),
            ),
            getExternalDownloaderGroup(
                downloadPreferences = downloadPreferences,
                basePreferences = basePreferences,
            ),
        )
    }

    @Composable
    private fun getExternalDownloaderGroup(
        downloadPreferences: DownloadPreferences,
        basePreferences: BasePreferences,
    ): Preference.PreferenceGroup {
        val useExternalDownloader = downloadPreferences.useExternalDownloader
        val externalDownloaderPreference = downloadPreferences.externalDownloaderSelection

        val pm = basePreferences.context.packageManager
        val installedPackages = pm.getInstalledPackages(0)
        val supportedDownloaders = installedPackages.filter {
            when (it.packageName) {
                "idm.internet.download.manager" -> true
                "idm.internet.download.manager.plus" -> true
                "idm.internet.download.manager.adm.lite" -> true
                "com.dv.adm" -> true
                else -> false
            }
        }
        val packageNames = supportedDownloaders.map { it.packageName }
        val packageNamesReadable = supportedDownloaders
            .map { pm.getApplicationLabel(it.applicationInfo!!).toString() }

        val packageNamesMap: Map<String, String> =
            mapOf("" to "None") + packageNames.zip(packageNamesReadable).toMap()

        return Preference.PreferenceGroup(
            title = stringResource(AYMR.strings.pref_category_external_downloader),
            preferenceItems = listOf(
                Preference.PreferenceItem.SwitchPreference(
                    preference = useExternalDownloader,
                    title = stringResource(AYMR.strings.pref_use_external_downloader),
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = externalDownloaderPreference,
                    entries = packageNamesMap.toMap(),
                    title = stringResource(AYMR.strings.pref_external_downloader_selection),
                ),
            ),
        )
    }
}
