package eu.kanade.presentation.more.settings.screen.player

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cast
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import eu.kanade.domain.base.BasePreferences
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.screen.SearchableSettings
import eu.kanade.tachiyomi.ui.player.AMNIS
import eu.kanade.tachiyomi.ui.player.JUST_PLAYER
import eu.kanade.tachiyomi.ui.player.MPV_KT
import eu.kanade.tachiyomi.ui.player.MPV_KT_PREVIEW
import eu.kanade.tachiyomi.ui.player.MPV_PLAYER
import eu.kanade.tachiyomi.ui.player.MPV_REMOTE
import eu.kanade.tachiyomi.ui.player.MX_PLAYER
import eu.kanade.tachiyomi.ui.player.MX_PLAYER_FREE
import eu.kanade.tachiyomi.ui.player.MX_PLAYER_PRO
import eu.kanade.tachiyomi.ui.player.NEXT_PLAYER
import eu.kanade.tachiyomi.ui.player.PlayerOrientation
import eu.kanade.tachiyomi.ui.player.VLC_PLAYER
import eu.kanade.tachiyomi.ui.player.WEB_VIDEO_CASTER
import eu.kanade.tachiyomi.ui.player.X_PLAYER
import eu.kanade.tachiyomi.ui.player.settings.PlayerPreferences
import eu.kanade.tachiyomi.ui.player.utils.ChapterSkipMode
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.toPersistentMap
import kotlinx.serialization.Serializable
import mihon.app.di.appGraph
import mihon.core.navigation.LocalNavigator
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

@Serializable
data object PlayerSettingsPlayerScreen : SearchableSettings {

    @ReadOnlyComposable
    @Composable
    override fun getTitleRes() = AYMR.strings.pref_player_internal

    @Composable
    override fun getPreferences(): List<Preference> {
        val context = LocalContext.current
        val navigator = LocalNavigator.current
        val appGraph = remember(context) { context.appGraph }
        val playerPreferences = appGraph.playerPreferences
        val look by remember(playerPreferences) { playerPreferences.playerLook() }.collectAsState()

        return listOf(
            Preference.PreferenceItem.TextPreference(
                title = stringResource(TLMR.strings.pref_player_look),
                subtitle = stringResource(look.titleRes),
                widget = { ChosenLookThumbnail(look) },
                onClick = { navigator.push(PlayerSettingsLookScreen) },
            ),
            Preference.PreferenceItem.ListPreference(
                preference = playerPreferences.progressPreference(),
                entries = persistentMapOf(
                    1.00F to stringResource(AYMR.strings.pref_progress_100),
                    0.95F to stringResource(AYMR.strings.pref_progress_95),
                    0.90F to stringResource(AYMR.strings.pref_progress_90),
                    0.85F to stringResource(AYMR.strings.pref_progress_85),
                    0.80F to stringResource(AYMR.strings.pref_progress_80),
                    0.75F to stringResource(AYMR.strings.pref_progress_75),
                    0.70F to stringResource(AYMR.strings.pref_progress_70),
                ),
                title = stringResource(TLMR.strings.pref_mark_as_seen_at),
            ),
            Preference.PreferenceItem.ListPreference(
                preference = playerPreferences.defaultPlayerOrientationType(),
                entries = PlayerOrientation.entries.associateWith {
                    stringResource(it.titleRes)
                }.toPersistentMap(),
                title = stringResource(AYMR.strings.pref_category_player_orientation),
            ),
            Preference.PreferenceItem.SwitchPreference(
                preference = playerPreferences.rememberPlayerBrightness(),
                title = stringResource(AYMR.strings.pref_remember_brightness),
            ),
            Preference.PreferenceItem.SwitchPreference(
                preference = playerPreferences.rememberPlayerVolume(),
                title = stringResource(AYMR.strings.pref_remember_volume),
            ),
            Preference.PreferenceItem.SwitchPreference(
                preference = playerPreferences.rememberTrackChoices(),
                title = stringResource(TLMR.strings.pref_remember_track_choices),
                subtitle = stringResource(TLMR.strings.pref_remember_track_choices_summary),
            ),
            Preference.PreferenceItem.SwitchPreference(
                preference = playerPreferences.preloadNextEpisode(),
                title = stringResource(TLMR.strings.pref_preload_next_episode),
                subtitle = stringResource(TLMR.strings.pref_preload_next_episode_summary),
            ),
            getSkippingGroup(playerPreferences = playerPreferences),
            getOutsideGroup(
                playerPreferences = playerPreferences,
                basePreferences = appGraph.basePreferences,
            ),
            Preference.PreferenceGroup(
                title = stringResource(MR.strings.label_more),
                preferenceItems = persistentListOf(
                    Preference.PreferenceItem.TextPreference(
                        title = stringResource(TLMR.strings.pref_player_casting),
                        subtitle = stringResource(TLMR.strings.pref_player_casting_summary),
                        icon = Icons.Outlined.Cast,
                        onClick = { navigator.push(PlayerSettingsCastScreen) },
                    ),
                    Preference.PreferenceItem.TextPreference(
                        title = stringResource(TLMR.strings.pref_player_servers),
                        subtitle = stringResource(TLMR.strings.pref_player_servers_summary),
                        icon = Icons.Outlined.Dns,
                        onClick = { navigator.push(PlayerSettingsServersScreen) },
                    ),
                    Preference.PreferenceItem.TextPreference(
                        title = stringResource(TLMR.strings.pref_player_more),
                        subtitle = stringResource(TLMR.strings.pref_player_more_summary),
                        icon = Icons.Outlined.Tune,
                        onClick = { navigator.push(PlayerSettingsMoreScreen) },
                    ),
                ),
            ),
        )
    }

    @Composable
    private fun getSkippingGroup(playerPreferences: PlayerPreferences): Preference.PreferenceGroup {
        val openingSkipMode = playerPreferences.openingSkipMode()
        val endingSkipMode = playerPreferences.endingSkipMode()
        val openingMode by openingSkipMode.collectAsState()
        val endingMode by endingSkipMode.collectAsState()
        val isIntroSkipEnabled = openingMode != ChapterSkipMode.Off || endingMode != ChapterSkipMode.Off
        val enableAniSkip = playerPreferences.aniSkipEnabled()

        return Preference.PreferenceGroup(
            title = stringResource(TLMR.strings.pref_player_skipping),
            preferenceItems = persistentListOf(
                Preference.PreferenceItem.ListPreference(
                    preference = openingSkipMode,
                    entries = ChapterSkipMode.OpeningModes.associateWith {
                        stringResource(it.titleRes)
                    }.toPersistentMap(),
                    title = stringResource(TLMR.strings.pref_opening_skip_mode),
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = endingSkipMode,
                    entries = ChapterSkipMode.EndingModes.associateWith {
                        stringResource(it.titleRes)
                    }.toPersistentMap(),
                    title = stringResource(TLMR.strings.pref_ending_skip_mode),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = enableAniSkip,
                    title = stringResource(AYMR.strings.pref_enable_aniskip),
                    enabled = isIntroSkipEnabled,
                ),
                Preference.PreferenceItem.InfoPreference(
                    title = stringResource(AYMR.strings.pref_category_player_aniskip_info),
                    enabled = isIntroSkipEnabled,
                ),
            ),
        )
    }

    @Composable
    private fun getOutsideGroup(
        playerPreferences: PlayerPreferences,
        basePreferences: BasePreferences,
    ): Preference.PreferenceGroup {
        val enablePip = playerPreferences.enablePip()
        val isPipEnabled by enablePip.collectAsState()

        val pm = basePreferences.context.packageManager
        val installedPackages = pm.getInstalledPackages(0)
        val supportedPlayers = installedPackages.filter { it.packageName in externalPlayers }

        val packageNames = supportedPlayers.map { it.packageName }
        val packageNamesReadable = supportedPlayers
            .map { pm.getApplicationLabel(it.applicationInfo!!).toString() }

        val packageNamesMap: Map<String, String> =
            packageNames.zip(packageNamesReadable)
                .toMap()

        return Preference.PreferenceGroup(
            title = stringResource(TLMR.strings.pref_player_outside),
            preferenceItems = listOfNotNull(
                Preference.PreferenceItem.SwitchPreference(
                    preference = enablePip,
                    title = stringResource(AYMR.strings.pref_enable_pip),
                ).takeIf { basePreferences.deviceHasPip },
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.pipOnExit(),
                    title = stringResource(AYMR.strings.pref_pip_on_exit),
                    enabled = isPipEnabled,
                ).takeIf { basePreferences.deviceHasPip },
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.alwaysUseExternalPlayer(),
                    title = stringResource(AYMR.strings.pref_always_use_external_player),
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = playerPreferences.externalPlayerPreference(),
                    entries = (mapOf("" to "None") + packageNamesMap).toPersistentMap(),
                    title = stringResource(AYMR.strings.pref_external_player_preference),
                ),
            ),
        )
    }
}

val externalPlayers = listOf(
    MPV_PLAYER,
    MX_PLAYER,
    MX_PLAYER_FREE,
    MX_PLAYER_PRO,
    VLC_PLAYER,
    MPV_KT,
    MPV_KT_PREVIEW,
    MPV_REMOTE,
    JUST_PLAYER,
    NEXT_PLAYER,
    X_PLAYER,
    WEB_VIDEO_CASTER,
    AMNIS,
)
