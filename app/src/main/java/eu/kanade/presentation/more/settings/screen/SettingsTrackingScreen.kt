package eu.kanade.presentation.more.settings.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import eu.kanade.domain.track.model.AutoTrackState
import eu.kanade.presentation.more.profile.ProfileActivity
import eu.kanade.presentation.more.profile.ProfileHeader
import eu.kanade.presentation.more.profile.ProfileLists
import eu.kanade.presentation.more.profile.ProfileNumbers
import eu.kanade.presentation.more.profile.rememberAniListAccount
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.tachiyomi.data.anilist.AniListUser
import eu.kanade.tachiyomi.data.track.Tracker
import eu.kanade.tachiyomi.data.track.anilist.AnilistApi
import eu.kanade.tachiyomi.data.track.myanimelist.MyAnimeListApi
import eu.kanade.tachiyomi.util.system.openInBrowser
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.serialization.Serializable
import mihon.app.di.appGraph
import mihon.core.navigation.LinkLibraryRoute
import mihon.core.navigation.LocalNavigator
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

@Serializable
data object SettingsTrackingScreen : SearchableSettings {

    @ReadOnlyComposable
    @Composable
    override fun getTitleRes() = TLMR.strings.profile_title

    @Composable
    override fun getPreferences(): List<Preference> {
        val context = LocalContext.current
        val trackPreferences = remember { context.appGraph.trackPreferences }
        val trackerManager = remember { context.appGraph.trackerManager }

        val navigator = LocalNavigator.current
        var logoutFrom by remember { mutableStateOf<Tracker?>(null) }
        logoutFrom?.let { tracker ->
            TrackingLogoutDialog(
                tracker = tracker,
                onDismissRequest = { logoutFrom = null },
            )
        }

        val accountTrackers = listOf(
            Preference.PreferenceItem.TrackerPreference(
                tracker = trackerManager.aniList,
                login = {
                    context.openInBrowser(
                        AnilistApi.authUrl(),
                        forceDefaultBrowser = true,
                    )
                },
                logout = { logoutFrom = trackerManager.aniList },
            ),
            Preference.PreferenceItem.TrackerPreference(
                tracker = trackerManager.myAnimeList,
                login = {
                    context.openInBrowser(
                        MyAnimeListApi.authUrl(),
                        forceDefaultBrowser = true,
                    )
                },
                logout = { logoutFrom = trackerManager.myAnimeList },
            ),
        )
        val account by rememberAniListAccount()
        return listOfNotNull(
            Preference.PreferenceItem.CustomPreference(
                title = stringResource(TLMR.strings.profile_title),
            ) {
                ProfileHeader(account)
            },
            account?.user?.let { getStatisticsGroup(it) },
            Preference.PreferenceGroup(
                title = stringResource(TLMR.strings.profile_accounts),
                isCompact = true,
                preferenceItems = accountTrackers,
            ),
            Preference.PreferenceGroup(
                title = stringResource(MR.strings.pref_category_tracking),
                isCompact = true,
                preferenceItems = listOf(
                    Preference.PreferenceItem.TextPreference(
                        title = stringResource(TLMR.strings.link_library),
                        subtitle = stringResource(TLMR.strings.link_library_summary),
                        onClick = { navigator.push(LinkLibraryRoute) },
                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        preference = trackPreferences.autoUpdateTrack,
                        title = stringResource(AYMR.strings.pref_auto_update_manga_sync),
                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        preference = trackPreferences.trackOnAddingToLibrary,
                        title = stringResource(AYMR.strings.pref_track_on_add_library),
                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        preference = trackPreferences.showNextEpisodeAiringTime,
                        title = stringResource(AYMR.strings.pref_show_next_episode_airing_time),
                    ),
                    Preference.PreferenceItem.ListPreference(
                        preference = trackPreferences.autoUpdateTrackOnMarkRead,
                        entries = AutoTrackState.entries
                            .associateWith { stringResource(it.titleRes) }
                            .toMap(),
                        title = stringResource(AYMR.strings.pref_auto_update_manga_on_mark_read),
                    ),
                    Preference.PreferenceItem.InfoPreference(stringResource(MR.strings.tracking_info)),
                ),
            ),
        )
    }

    /** What AniList knows about the user. */
    @Composable
    private fun getStatisticsGroup(user: AniListUser): Preference.PreferenceGroup {
        return Preference.PreferenceGroup(
            title = stringResource(TLMR.strings.profile_statistics),
            preferenceItems = listOf(
                Preference.PreferenceItem.CustomPreference(
                    title = stringResource(TLMR.strings.profile_statistics),
                ) {
                    ProfileNumbers(user.statistics)
                },
                Preference.PreferenceItem.CustomPreference(
                    title = stringResource(TLMR.strings.profile_activity),
                ) {
                    ProfileActivity(user.activity)
                },
                Preference.PreferenceItem.CustomPreference(
                    title = stringResource(TLMR.strings.profile_lists),
                ) {
                    ProfileLists(user.statistics)
                },
            ),
        )
    }

    @Composable
    private fun TrackingLogoutDialog(
        tracker: Tracker,
        onDismissRequest: () -> Unit,
    ) {
        val context = LocalContext.current
        AlertDialog(
            onDismissRequest = onDismissRequest,
            title = {
                Text(
                    text = stringResource(MR.strings.logout_title, tracker.name),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall)) {
                    OutlinedButton(
                        modifier = Modifier.weight(1f),
                        onClick = onDismissRequest,
                    ) {
                        Text(text = stringResource(MR.strings.action_cancel))
                    }
                    Button(
                        modifier = Modifier.weight(1f),
                        onClick = {
                            tracker.logout()
                            onDismissRequest()
                            context.toast(MR.strings.logout_success)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
                    ) {
                        Text(text = stringResource(MR.strings.logout))
                    }
                }
            },
        )
    }
}
