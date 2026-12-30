package eu.kanade.domain.ui

import android.text.format.DateFormat
import com.materialkolor.PaletteStyle
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.domain.ui.model.AppTheme
import eu.kanade.domain.ui.model.BarStyle
import eu.kanade.domain.ui.model.EntryHeader
import eu.kanade.domain.ui.model.EntryLayout
import eu.kanade.domain.ui.model.NavStyle
import eu.kanade.domain.ui.model.StartScreen
import eu.kanade.domain.ui.model.TabletUiMode
import eu.kanade.domain.ui.model.ThemeMode
import eu.kanade.domain.ui.model.TimeFormat
import eu.kanade.domain.ui.model.rememberBarTabs
import eu.kanade.tachiyomi.util.system.DeviceUtil
import eu.kanade.tachiyomi.util.system.isDynamicColorAvailable
import logcat.LogPriority
import tachiyomi.core.common.preference.Preference
import tachiyomi.core.common.preference.PreferenceStore
import tachiyomi.core.common.preference.getEnum
import tachiyomi.core.common.util.system.logcat
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.time.format.FormatStyle
import java.util.Locale

@Inject
@SingleIn(AppScope::class)
class UiPreferences(
    private val preferenceStore: PreferenceStore,
) {

    val themeMode: Preference<ThemeMode> = preferenceStore.getEnum("pref_theme_mode_key", ThemeMode.SYSTEM)

    val appTheme: Preference<AppTheme> = preferenceStore.getEnum("pref_app_theme", AppTheme.ANIMEGA)

    val colorTheme: Preference<Int> = preferenceStore.getInt("pref_color_theme", 0)

    val themeDarkAmoled: Preference<Boolean> = preferenceStore.getBoolean("pref_theme_dark_amoled_key", false)
    val imagesInDescription: Preference<Boolean> = preferenceStore.getBoolean("pref_render_images_description", true)

    val relativeTime: Preference<Boolean> = preferenceStore.getBoolean("relative_time_v2", true)

    val dateFormat: Preference<String> = preferenceStore.getString("app_date_format", "")

    val timeFormat: Preference<TimeFormat> = preferenceStore.getEnum("app_time_format", TimeFormat.FOLLOW_LANGUAGE)

    val showEpisodeTimestamps: Preference<Boolean> =
        preferenceStore.getBoolean("pref_show_episode_release_timestamp", true)

    val showChapterTimestamps: Preference<Boolean> =
        preferenceStore.getBoolean("pref_show_chapter_release_timestamp", true)

    val tabletUiMode: Preference<TabletUiMode> = preferenceStore.getEnum("tablet_ui_mode", TabletUiMode.AUTOMATIC)

    val startScreen: Preference<StartScreen> = preferenceStore.getEnum("start_screen", StartScreen.HOME)

    val barStyle: Preference<BarStyle> = preferenceStore.getEnum("pref_bar_style", BarStyle.DEFAULT)

    /** The names of the tabs in the bar, empty until the user changes them. See [rememberBarTabs]. */
    val barTabs: Preference<Set<String>> = preferenceStore.getStringSet("pref_bar_tabs", emptySet())

    val barHasGlass: Preference<Boolean> = preferenceStore.getBoolean("pref_bar_has_glass", false)

    val barHidesOnScroll: Preference<Boolean> = preferenceStore.getBoolean("pref_bar_hides_on_scroll", false)

    // Only read until the tabs are changed, like the three switches for tabs below
    val navStyle: Preference<NavStyle> = preferenceStore.getEnum(
        "bottom_rail_nav_style",
        NavStyle.MOVE_UPDATES_AND_HISTORY_TO_MORE,
    )

    // SY -->
    val showNavUpdates: Preference<Boolean> = preferenceStore.getBoolean("pref_show_updates_button", true)
    val showNavHistory: Preference<Boolean> = preferenceStore.getBoolean("pref_show_history_button", true)
    val showHomeTab: Preference<Boolean> = preferenceStore.getBoolean("pref_show_home_tab", true)
    val bottomBarLabels: Preference<Boolean> = preferenceStore.getBoolean("pref_show_bottom_bar_labels", true)
    val expandFilters: Preference<Boolean> = preferenceStore.getBoolean("eh_expand_filters", false)

    // SY <--
    // KMK -->
    val expandRelatedAnimes: Preference<Boolean> = preferenceStore.getBoolean("expand_related_animes", true)

    val relatedAnimesInOverflow: Preference<Boolean> = preferenceStore.getBoolean("related_animes_in_overflow", false)

    val showHomeOnRelatedAnimes: Preference<Boolean> = preferenceStore.getBoolean("show_home_on_related_animes", true)

    val showCast: Preference<Boolean> = preferenceStore.getBoolean("show_cast", true)

    // KMK - Cover-based theme -->
    val customThemeStyle: Preference<PaletteStyle> =
        preferenceStore.getEnum("pref_custom_theme_style_key", PaletteStyle.Fidelity)

    val themeCoverBased: Preference<Boolean> =
        preferenceStore.getBoolean("pref_theme_cover_based_key", true)

    val themeCoverBasedStyle: Preference<PaletteStyle> =
        preferenceStore.getEnum("pref_theme_cover_based_style_key", PaletteStyle.Vibrant)

    val entryLayout: Preference<EntryLayout> = preferenceStore.getEnum("pref_entry_layout", EntryLayout.NEW)

    val entryHeader: Preference<EntryHeader> = preferenceStore.getEnum("pref_entry_header", EntryHeader.CARD)

    val usePanoramaCoverMangaInfo: Preference<Boolean> =
        preferenceStore.getBoolean("use_panorama_cover_manga_info", false)

    val showDownloadsAsList: Preference<Boolean> =
        preferenceStore.getBoolean("pref_downloads_as_list", false)

    val topAlignCover: Preference<Boolean> =
        preferenceStore.getBoolean("top_align_cover", false)
    // KMK <--

    /** What Home shows and in which order, empty until the user changes it. */
    val homeSections: Preference<String> = preferenceStore.getString("pref_home_sections", "")

    val homeCalendarOnlyLibrary: Preference<Boolean> =
        preferenceStore.getBoolean("pref_home_calendar_only_library", false)

    /** See [eu.kanade.domain.ui.model.parseRecentSearches]. Stays on this phone and out of backups. */
    val recentTitleSearches: Preference<String> =
        preferenceStore.getString(Preference.appStateKey("recent_title_searches"), "")

    /** For those who used the app before [AppTheme.ANIMEGA] became the default and never chose a theme. */
    fun keepFormerDefaultTheme() {
        val name = preferenceStore.getString(appTheme.key(), "").get()
        if (AppTheme.entries.any { it.name == name }) return
        appTheme.set(if (DeviceUtil.isDynamicColorAvailable) AppTheme.MONET else AppTheme.DEFAULT)
    }

    companion object {
        fun dateFormat(format: String, locale: Locale = Locale.getDefault()): DateTimeFormatter = when (format) {
            "" -> DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT).withLocale(locale)
            else -> DateTimeFormatter.ofPattern(format, locale)
        }

        fun timeFormat(timeFormat: TimeFormat, locale: Locale, is24HourSystem: Boolean): DateTimeFormatter {
            val use24Hours = when (timeFormat) {
                TimeFormat.FOLLOW_LANGUAGE -> {
                    return DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale)
                }

                TimeFormat.FOLLOW_SYSTEM -> is24HourSystem

                TimeFormat.HOURS_24 -> true

                TimeFormat.HOURS_12 -> false
            }

            val skeleton = if (use24Hours) "Hm" else "hm"
            val pattern = DateFormat.getBestDateTimePattern(locale, skeleton)
            return try {
                DateTimeFormatter.ofPattern(pattern, locale)
            } catch (e: IllegalArgumentException) {
                val fallbackPattern = if (use24Hours) "HH:mm" else "h:mm a"
                logcat(LogPriority.ERROR, e) {
                    "Failed to apply best pattern ('$pattern'), falling back to '$fallbackPattern'"
                }
                DateTimeFormatter.ofPattern(fallbackPattern, locale)
            }
        }

        fun dateTimeFormat(
            dateFormat: String,
            timeFormat: TimeFormat,
            locale: Locale,
            is24HourSystem: Boolean,
        ): DateTimeFormatter {
            return DateTimeFormatterBuilder()
                .append(dateFormat(dateFormat, locale))
                .appendLiteral(' ')
                .append(timeFormat(timeFormat, locale, is24HourSystem))
                .toFormatter(locale)
        }
    }
}
