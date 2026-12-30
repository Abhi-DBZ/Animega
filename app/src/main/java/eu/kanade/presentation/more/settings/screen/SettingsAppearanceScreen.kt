package eu.kanade.presentation.more.settings.screen

import android.app.Activity
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.core.app.ActivityCompat
import com.materialkolor.PaletteStyle
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.domain.ui.model.AppTheme
import eu.kanade.domain.ui.model.EntryHeader
import eu.kanade.domain.ui.model.EntryLayout
import eu.kanade.domain.ui.model.StartScreen
import eu.kanade.domain.ui.model.TabletUiMode
import eu.kanade.domain.ui.model.ThemeMode
import eu.kanade.domain.ui.model.TimeFormat
import eu.kanade.domain.ui.model.rememberBarTabs
import eu.kanade.domain.ui.model.setAppCompatDelegateThemeMode
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.screen.appearance.ChosenBarThumbnail
import eu.kanade.presentation.more.settings.screen.appearance.SettingsCoversScreen
import eu.kanade.presentation.more.settings.screen.appearance.SettingsNavigationStyleScreen
import eu.kanade.presentation.more.settings.screen.appearance.SettingsTitlePagesScreen
import eu.kanade.presentation.more.settings.widget.AppThemeModePreferenceWidget
import eu.kanade.presentation.more.settings.widget.AppThemePreferenceWidget
import eu.kanade.presentation.more.settings.widget.EntryLayoutPreferenceWidget
import eu.kanade.presentation.util.rememberIs24HourSystem
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toJavaLocalDateTime
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.Serializable
import mihon.app.di.appGraph
import mihon.core.navigation.AppCustomThemeColorPickerRoute
import mihon.core.navigation.AppLanguageRoute
import mihon.core.navigation.LocalNavigator
import mihon.presentation.core.util.isTabletUi
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState
import kotlin.time.Clock

@Serializable
data object SettingsAppearanceScreen : SearchableSettings {

    @ReadOnlyComposable
    @Composable
    override fun getTitleRes() = MR.strings.pref_category_appearance

    @Composable
    override fun getPreferences(): List<Preference> {
        val context = LocalContext.current
        val uiPreferences = remember { context.appGraph.uiPreferences }

        return listOf(
            getThemeGroup(uiPreferences = uiPreferences),
            getTitlePagesGroup(uiPreferences = uiPreferences),
            getNavigationGroup(uiPreferences = uiPreferences),
            getLanguageGroup(uiPreferences = uiPreferences),
        )
    }

    @Composable
    @Suppress("SpreadOperator")
    private fun getThemeGroup(
        uiPreferences: UiPreferences,
    ): Preference.PreferenceGroup {
        val context = LocalContext.current
        val navigator = LocalNavigator.current

        val themeModePref = uiPreferences.themeMode
        val themeMode by themeModePref.collectAsState()

        val appThemePref = uiPreferences.appTheme
        val appTheme by appThemePref.collectAsState()

        val amoledPref = uiPreferences.themeDarkAmoled
        val amoled by amoledPref.collectAsState()

        val customPreferenceItem = if (appTheme == AppTheme.CUSTOM) {
            listOf(
                Preference.PreferenceItem.TextPreference(
                    title = stringResource(TLMR.strings.pref_custom_color),
                    subtitle = stringResource(TLMR.strings.custom_color_description),
                    onClick = { navigator.push(AppCustomThemeColorPickerRoute) },
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = uiPreferences.customThemeStyle,
                    entries = paletteStyleEntries(),
                    title = stringResource(TLMR.strings.pref_custom_theme_style),
                    onValueChanged = {
                        (context as? Activity)?.let { ActivityCompat.recreate(it) }
                        true
                    },
                ),
            )
        } else {
            emptyList()
        }

        return Preference.PreferenceGroup(
            title = stringResource(MR.strings.pref_category_theme),
            preferenceItems = listOf(
                Preference.PreferenceItem.CustomPreference(
                    title = stringResource(MR.strings.pref_app_theme),
                ) {
                    Column {
                        AppThemeModePreferenceWidget(
                            value = themeMode,
                            onItemClick = {
                                themeModePref.set(it)
                                setAppCompatDelegateThemeMode(it)
                            },
                        )

                        AppThemePreferenceWidget(
                            value = appTheme,
                            amoled = amoled,
                            onItemClick = { appThemePref.set(it) },
                        )
                    }
                },
                *customPreferenceItem.toTypedArray(),
                Preference.PreferenceItem.SwitchPreference(
                    preference = amoledPref,
                    title = stringResource(MR.strings.pref_dark_theme_pure_black),
                    enabled = themeMode != ThemeMode.LIGHT,
                    onValueChanged = {
                        (context as? Activity)?.let { ActivityCompat.recreate(it) }
                        true
                    },
                ),
            ),
        )
    }

    // KMK -->
    @Composable
    private fun paletteStyleEntries(): Map<PaletteStyle, String> {
        return mapOf(
            PaletteStyle.TonalSpot to stringResource(TLMR.strings.pref_theme_cover_based_style_tonalspot),
            PaletteStyle.Neutral to stringResource(TLMR.strings.pref_theme_cover_based_style_neutral),
            PaletteStyle.Vibrant to stringResource(TLMR.strings.pref_theme_cover_based_style_vibrant),
            PaletteStyle.Expressive to stringResource(TLMR.strings.pref_theme_cover_based_style_expressive),
            PaletteStyle.Rainbow to stringResource(TLMR.strings.pref_theme_cover_based_style_rainbow),
            PaletteStyle.FruitSalad to stringResource(TLMR.strings.pref_theme_cover_based_style_fruitsalad),
            PaletteStyle.Monochrome to stringResource(TLMR.strings.pref_theme_cover_based_style_monochrome),
            PaletteStyle.Fidelity to stringResource(TLMR.strings.pref_theme_cover_based_style_fidelity),
            PaletteStyle.Content to stringResource(TLMR.strings.pref_theme_cover_based_style_content),
        )
    }

    @Composable
    private fun getTitlePagesGroup(
        uiPreferences: UiPreferences,
    ): Preference.PreferenceGroup {
        val navigator = LocalNavigator.current
        val themeCoverBased by uiPreferences.themeCoverBased.collectAsState()
        val entryLayout by uiPreferences.entryLayout.collectAsState()
        val isModern = entryLayout == EntryLayout.NEW
        val usePanoramaCover by uiPreferences.usePanoramaCoverMangaInfo.collectAsState()

        return Preference.PreferenceGroup(
            title = stringResource(TLMR.strings.pref_title_pages),
            preferenceItems = listOfNotNull(
                Preference.PreferenceItem.CustomPreference(
                    title = stringResource(TLMR.strings.pref_entry_layout),
                ) {
                    EntryLayoutPreferenceWidget(
                        value = entryLayout,
                        onItemClick = { uiPreferences.entryLayout.set(it) },
                    )
                },
                Preference.PreferenceItem.ListPreference(
                    preference = uiPreferences.entryHeader,
                    entries = EntryHeader.entries.associateWith { stringResource(it.titleRes) },
                    title = stringResource(TLMR.strings.pref_entry_header),
                ).takeIf { isModern },
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.usePanoramaCoverMangaInfo,
                    title = stringResource(TLMR.strings.pref_panorama_cover),
                    subtitle = stringResource(TLMR.strings.pref_panorama_cover_summary),
                ).takeIf { !isModern },
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.topAlignCover,
                    title = stringResource(TLMR.strings.pref_top_align_cover),
                    subtitle = stringResource(TLMR.strings.pref_top_align_cover_summary),
                    enabled = !usePanoramaCover,
                ).takeIf { !isModern },
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.themeCoverBased,
                    title = stringResource(TLMR.strings.pref_theme_cover_based),
                    subtitle = stringResource(TLMR.strings.pref_theme_cover_based_summary),
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = uiPreferences.themeCoverBasedStyle,
                    entries = paletteStyleEntries(),
                    title = stringResource(TLMR.strings.pref_theme_cover_based_style),
                    enabled = themeCoverBased,
                ),
                Preference.PreferenceItem.TextPreference(
                    title = stringResource(TLMR.strings.pref_title_pages_more),
                    subtitle = stringResource(TLMR.strings.pref_title_pages_more_summary),
                    onClick = { navigator.push(SettingsTitlePagesScreen) },
                ),
            ),
        )
    }
    // KMK <--

    @Composable
    private fun getNavigationGroup(
        uiPreferences: UiPreferences,
    ): Preference.PreferenceGroup {
        val context = LocalContext.current
        val navigator = LocalNavigator.current
        val barStyle by uiPreferences.barStyle.collectAsState()
        val startScreen by uiPreferences.startScreen.collectAsState()
        val tabsInBar = rememberBarTabs().inBar
        val isTablet = isTabletUi()

        return Preference.PreferenceGroup(
            title = stringResource(TLMR.strings.pref_category_navigation),
            preferenceItems = listOf(
                Preference.PreferenceItem.TextPreference(
                    title = stringResource(MR.strings.pref_navigation_style),
                    // Tablets have the tabs at the side in every style
                    subtitle = stringResource(if (isTablet) TLMR.strings.pref_bar_tabs else barStyle.titleRes),
                    widget = if (isTablet) null else ({ ChosenBarThumbnail() }),
                    onClick = { navigator.push(SettingsNavigationStyleScreen) },
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = uiPreferences.startScreen,
                    entries = StartScreen.entries
                        .filter { it.tab in tabsInBar || it == startScreen }
                        .associateWith { stringResource(it.titleRes) },
                    title = stringResource(AYMR.strings.pref_start_screen),
                    onValueChanged = {
                        context.toast(MR.strings.requires_app_restart)
                        true
                    },
                ),
                Preference.PreferenceItem.TextPreference(
                    title = stringResource(TLMR.strings.pref_covers),
                    subtitle = stringResource(TLMR.strings.pref_covers_summary),
                    onClick = { navigator.push(SettingsCoversScreen) },
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = uiPreferences.tabletUiMode,
                    entries = TabletUiMode.entries
                        .associateWith { stringResource(it.titleRes) },
                    title = stringResource(MR.strings.pref_tablet_ui_mode),
                    onValueChanged = {
                        context.toast(MR.strings.requires_app_restart)
                        true
                    },
                ),
            ),
        )
    }

    @Composable
    private fun getLanguageGroup(
        uiPreferences: UiPreferences,
    ): Preference.PreferenceGroup {
        val navigator = LocalNavigator.current
        val locale = LocalLocale.current
        val is24HourSystem = rememberIs24HourSystem()

        val now = remember { Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).toJavaLocalDateTime() }

        val dateFormat by uiPreferences.dateFormat.collectAsState()
        val formattedDateNow = remember(dateFormat) {
            UiPreferences.dateFormat(dateFormat, locale.platformLocale).format(now)
        }

        return Preference.PreferenceGroup(
            title = stringResource(TLMR.strings.pref_category_language_time),
            preferenceItems = listOf(
                Preference.PreferenceItem.TextPreference(
                    title = stringResource(MR.strings.pref_app_language),
                    onClick = { navigator.push(AppLanguageRoute) },
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = uiPreferences.dateFormat,
                    entries = DateFormats
                        .associateWith {
                            val formattedDate = UiPreferences.dateFormat(it, locale.platformLocale).format(now)
                            "${it.ifEmpty { stringResource(MR.strings.label_default) }} ($formattedDate)"
                        },
                    title = stringResource(MR.strings.pref_date_format),
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = uiPreferences.timeFormat,
                    entries = TimeFormat.entries
                        .associateWith {
                            val formattedTime = UiPreferences.timeFormat(
                                it,
                                locale.platformLocale,
                                is24HourSystem,
                            ).format(now)
                            "${stringResource(it.titleRes)} ($formattedTime)"
                        },
                    title = stringResource(MR.strings.pref_time_format),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.relativeTime,
                    title = stringResource(MR.strings.pref_relative_format),
                    subtitle = stringResource(
                        MR.strings.pref_relative_format_summary,
                        stringResource(MR.strings.relative_time_today),
                        formattedDateNow,
                    ),
                ),
            ),
        )
    }
}

private val DateFormats = listOf(
    "", // Default
    "MM/dd/yy",
    "dd/MM/yy",
    "yyyy-MM-dd",
    "dd MMM yyyy",
    "MMM dd, yyyy",
)
