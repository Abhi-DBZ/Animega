package eu.kanade.presentation.more.settings.screen.appearance

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import eu.kanade.domain.ui.model.BarStyle
import eu.kanade.domain.ui.model.BarTab
import eu.kanade.domain.ui.model.StartScreen
import eu.kanade.domain.ui.model.rememberBarTabs
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.PreferenceScreen
import eu.kanade.presentation.more.settings.screen.SearchableSettings
import eu.kanade.tachiyomi.ui.home.canBlurBehindBar
import kotlinx.serialization.Serializable
import mihon.app.di.appGraph
import mihon.core.navigation.LocalBackButtonVisibility
import mihon.core.navigation.LocalNavigator
import mihon.presentation.core.util.isTabletUi
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

/** The bar with the main tabs: how it looks and what is in it. */
@Serializable
data object SettingsNavigationStyleScreen : SearchableSettings {

    @ReadOnlyComposable
    @Composable
    override fun getTitleRes() = MR.strings.pref_navigation_style

    @Composable
    override fun RowScope.AppBarAction() {
        val context = LocalContext.current
        val preferences = remember(context) { context.appGraph.uiPreferences }
        TextButton(
            onClick = {
                listOf(
                    preferences.barStyle,
                    preferences.barTabs,
                    preferences.navStyle,
                    preferences.showHomeTab,
                    preferences.showNavUpdates,
                    preferences.showNavHistory,
                    preferences.bottomBarLabels,
                    preferences.barHasGlass,
                    preferences.barHidesOnScroll,
                ).forEach { it.delete() }
            },
        ) {
            Text(text = stringResource(MR.strings.action_reset))
        }
    }

    /** Like the other pages of the settings, with a preview that stays in sight. */
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.current
        val hasBackButton = LocalBackButtonVisibility.current
        val hasRoomForPreview = !isTabletUi() && LocalConfiguration.current.screenHeightDp >= MIN_HEIGHT_WITH_PREVIEW
        val navigateUp: () -> Unit = { navigator.pop() }

        Scaffold(
            topBar = { scrollBehavior ->
                AppBar(
                    title = stringResource(getTitleRes()),
                    navigateUp = navigateUp.takeIf { hasBackButton },
                    actions = { AppBarAction() },
                    scrollBehavior = scrollBehavior,
                )
            },
        ) { contentPadding ->
            Column(modifier = Modifier.padding(top = contentPadding.calculateTopPadding())) {
                if (hasRoomForPreview) ChosenBarPreview()
                PreferenceScreen(
                    items = getPreferences(),
                    contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding()),
                )
            }
        }
    }

    @Composable
    override fun getPreferences(): List<Preference> {
        val context = LocalContext.current
        val preferences = remember(context) { context.appGraph.uiPreferences }
        val style by preferences.barStyle.collectAsState()
        val tabs = rememberBarTabs()
        val isTablet = isTabletUi()
        val hasRoomForNames = isTablet || style.hasRoomForNames(tabs.inBar.size)

        // Tablets have the tabs at the side, where only the tabs and their names count
        return listOfNotNull(
            Preference.PreferenceGroup(
                title = stringResource(TLMR.strings.subtitle_look_style),
                preferenceItems = listOf(
                    Preference.PreferenceItem.CustomPreference(
                        title = stringResource(MR.strings.pref_navigation_style),
                    ) {
                        BarStylePicker(value = style, onChange = preferences.barStyle::set)
                    },
                ),
            ).takeIf { !isTablet },
            Preference.PreferenceGroup(
                title = stringResource(TLMR.strings.pref_bar_tabs),
                preferenceItems = listOf(
                    Preference.PreferenceItem.CustomPreference(
                        title = stringResource(TLMR.strings.pref_bar_tabs),
                    ) {
                        BarTabsPicker(
                            shown = tabs.inBar,
                            onToggle = { tab ->
                                val shown = BarTab.entries.filter { it.route in tabs.inBar }.toSet()
                                val changed = if (tab in shown) shown - tab else shown + tab
                                preferences.barTabs.set(changed.map { it.name }.toSet())
                                // The app can't start with a page that isn't in the bar
                                if (changed.none { it.route == preferences.startScreen.get().tab }) {
                                    preferences.startScreen.set(
                                        if (BarTab.HOME in changed) StartScreen.HOME else StartScreen.ANIME,
                                    )
                                }
                            },
                        )
                    },
                    Preference.PreferenceItem.InfoPreference(stringResource(TLMR.strings.pref_bar_tabs_summary)),
                ),
            ),
            Preference.PreferenceGroup(
                title = stringResource(TLMR.strings.pref_player_more),
                preferenceItems = listOfNotNull(
                    Preference.PreferenceItem.SwitchPreference(
                        preference = preferences.bottomBarLabels,
                        title = stringResource(TLMR.strings.pref_show_bottom_bar_labels),
                        subtitle = stringResource(TLMR.strings.pref_bar_no_names).takeIf { !hasRoomForNames },
                        enabled = hasRoomForNames,
                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        preference = preferences.barHasGlass,
                        title = stringResource(TLMR.strings.pref_bar_glass),
                        subtitle = stringResource(TLMR.strings.pref_bar_glass_summary),
                    ).takeIf { !isTablet && canBlurBehindBar },
                    Preference.PreferenceItem.SwitchPreference(
                        preference = preferences.barHidesOnScroll,
                        title = stringResource(TLMR.strings.pref_bar_hide),
                        subtitle = stringResource(TLMR.strings.pref_bar_hide_summary),
                        // That one shrinks instead
                        enabled = style != BarStyle.FOLDING,
                    ).takeIf { !isTablet },
                ),
            ),
        )
    }
}

private const val MIN_HEIGHT_WITH_PREVIEW = 640
