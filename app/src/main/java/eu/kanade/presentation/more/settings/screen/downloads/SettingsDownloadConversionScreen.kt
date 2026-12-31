package eu.kanade.presentation.more.settings.screen.downloads

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.screen.SearchableSettings
import kotlinx.serialization.Serializable
import mihon.app.di.appGraph
import tachiyomi.domain.download.service.DownloadAudioFormat
import tachiyomi.domain.download.service.DownloadContainer
import tachiyomi.domain.download.service.DownloadConversionPreset
import tachiyomi.domain.download.service.DownloadConversionQuality
import tachiyomi.domain.download.service.DownloadVideoCodec
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

/** The format downloaded episodes are converted to. */
@Serializable
data object SettingsDownloadConversionScreen : SearchableSettings {

    @ReadOnlyComposable
    @Composable
    override fun getTitleRes() = TLMR.strings.pref_category_download_conversion

    @Composable
    override fun getPreferences(): List<Preference> {
        val context = LocalContext.current
        val downloadPreferences = remember { context.appGraph.downloadPreferences }
        val convertDownloads by downloadPreferences.convertDownloads.collectAsState()
        val preset by downloadPreferences.conversionPreset.collectAsState()
        val custom = convertDownloads && preset == DownloadConversionPreset.CUSTOM

        return listOf(
            Preference.PreferenceItem.SwitchPreference(
                preference = downloadPreferences.convertDownloads,
                title = stringResource(TLMR.strings.pref_convert_downloads),
                subtitle = stringResource(TLMR.strings.pref_convert_downloads_summary),
            ),
            Preference.PreferenceItem.ListPreference(
                preference = downloadPreferences.conversionPreset,
                entries = mapOf(
                    DownloadConversionPreset.AUTOMATIC to stringResource(TLMR.strings.download_preset_automatic),
                    DownloadConversionPreset.BALANCED to stringResource(TLMR.strings.download_preset_balanced),
                    DownloadConversionPreset.COMPATIBLE to stringResource(TLMR.strings.download_preset_compatible),
                    DownloadConversionPreset.SPACE_SAVER to stringResource(
                        TLMR.strings.download_preset_space_saver,
                    ),
                    DownloadConversionPreset.CUSTOM to stringResource(TLMR.strings.download_preset_custom),
                ),
                title = stringResource(TLMR.strings.pref_conversion_preset),
                enabled = convertDownloads,
            ),
            Preference.PreferenceItem.ListPreference(
                preference = downloadPreferences.convertedContainer,
                entries = mapOf(
                    DownloadContainer.MKV to stringResource(TLMR.strings.download_container_mkv),
                    DownloadContainer.MP4 to stringResource(TLMR.strings.download_container_mp4),
                ),
                title = stringResource(TLMR.strings.pref_converted_container),
                enabled = custom,
            ),
            Preference.PreferenceItem.ListPreference(
                preference = downloadPreferences.convertedVideoCodec,
                entries = mapOf(
                    DownloadVideoCodec.ORIGINAL to stringResource(TLMR.strings.download_video_codec_original),
                    DownloadVideoCodec.H265 to stringResource(TLMR.strings.download_video_codec_h265),
                    DownloadVideoCodec.H264 to stringResource(TLMR.strings.download_video_codec_h264),
                ),
                title = stringResource(TLMR.strings.pref_converted_video_codec),
                enabled = custom,
            ),
            Preference.PreferenceItem.ListPreference(
                preference = downloadPreferences.convertedMaxHeight,
                entries = CONVERTED_HEIGHTS.associateWith { height ->
                    if (height == 0) stringResource(TLMR.strings.download_max_height_original) else "${height}p"
                },
                title = stringResource(TLMR.strings.pref_converted_max_height),
                enabled = custom,
            ),
            Preference.PreferenceItem.ListPreference(
                preference = downloadPreferences.convertedQuality,
                entries = mapOf(
                    DownloadConversionQuality.HIGH to stringResource(TLMR.strings.download_quality_high),
                    DownloadConversionQuality.BALANCED to stringResource(TLMR.strings.download_quality_balanced),
                    DownloadConversionQuality.SMALL to stringResource(TLMR.strings.download_quality_small),
                ),
                title = stringResource(TLMR.strings.pref_converted_quality),
                enabled = custom,
            ),
            Preference.PreferenceItem.ListPreference(
                preference = downloadPreferences.convertedAudio,
                entries = mapOf(
                    DownloadAudioFormat.ORIGINAL to stringResource(TLMR.strings.download_audio_original),
                    DownloadAudioFormat.AAC to stringResource(TLMR.strings.download_audio_aac),
                ),
                title = stringResource(TLMR.strings.pref_converted_audio),
                enabled = custom,
            ),
            Preference.PreferenceItem.SwitchPreference(
                preference = downloadPreferences.deleteOriginalAfterConverting,
                title = stringResource(TLMR.strings.pref_delete_original_after_converting),
                subtitle = stringResource(TLMR.strings.pref_delete_original_after_converting_summary),
                enabled = convertDownloads,
            ),
            Preference.PreferenceItem.InfoPreference(
                stringResource(TLMR.strings.download_conversion_info),
            ),
        )
    }
}

/** Heights offered for converted downloads; 0 keeps the video's own. */
private val CONVERTED_HEIGHTS = listOf(0, 2160, 1440, 1080, 720, 480)
