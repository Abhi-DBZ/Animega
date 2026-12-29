package eu.kanade.presentation.more.settings.screen.appearance

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.library.components.CommonEntryItemDefaults
import eu.kanade.presentation.library.components.EntryCompactGridItem
import eu.kanade.presentation.library.components.GridItemPadding
import eu.kanade.presentation.library.components.LocalCoverCorner
import eu.kanade.presentation.library.components.coverColumnsPreference
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.screen.SearchableSettings
import kotlinx.serialization.Serializable
import mihon.app.di.appGraph
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.domain.entries.EntryCover
import tachiyomi.domain.entries.anime.model.asAnimeCover
import tachiyomi.domain.entries.manga.model.asMangaCover
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

/** The look of covers in the libraries and in Browse, all in one place. */
@Serializable
data object SettingsCoversScreen : SearchableSettings {

    @ReadOnlyComposable
    @Composable
    override fun getTitleRes() = TLMR.strings.pref_covers

    @Composable
    override fun getPreferences(): List<Preference> {
        val context = LocalContext.current
        val preferences = remember(context) { context.appGraph.libraryPreferences }
        val columnsPreference = coverColumnsPreference()

        val corner by preferences.coverCorner.collectAsState()
        val columns by columnsPreference.collectAsState()
        val titleSize by preferences.titleTextSize.collectAsState()

        return listOf(
            Preference.PreferenceGroup(
                title = stringResource(TLMR.strings.pref_covers_preview),
                preferenceItems = listOf(
                    Preference.PreferenceItem.CustomPreference(
                        title = stringResource(TLMR.strings.pref_covers_preview),
                    ) {
                        CoversPreview(columns = columns, titleSize = titleSize)
                    },
                ),
            ),
            Preference.PreferenceGroup(
                title = stringResource(TLMR.strings.pref_covers_shared),
                preferenceItems = listOf(
                    Preference.PreferenceItem.SliderPreference(
                        value = corner,
                        valueRange = 0..24,
                        title = stringResource(TLMR.strings.pref_cover_corner),
                        onValueChanged = {
                            preferences.coverCorner.set(it)
                            true
                        },
                    ),
                    Preference.PreferenceItem.SliderPreference(
                        value = columns,
                        valueRange = 0..10,
                        title = stringResource(MR.strings.pref_library_columns),
                        subtitle = if (columns > 0) columns.toString() else stringResource(MR.strings.label_auto),
                        onValueChanged = {
                            columnsPreference.set(it)
                            true
                        },
                    ),
                    Preference.PreferenceItem.SliderPreference(
                        value = titleSize,
                        valueRange = 10..20,
                        title = stringResource(TLMR.strings.library_title_size),
                        onValueChanged = {
                            preferences.titleTextSize.set(it)
                            true
                        },
                    ),
                    Preference.PreferenceItem.TextPreference(
                        title = stringResource(MR.strings.action_reset),
                        subtitle = stringResource(TLMR.strings.pref_covers_reset_summary),
                        onClick = {
                            preferences.coverCorner.delete()
                            preferences.portraitColumns.delete()
                            preferences.landscapeColumns.delete()
                            preferences.titleTextSize.delete()
                        },
                    ),
                    Preference.PreferenceItem.InfoPreference(stringResource(TLMR.strings.pref_covers_shared_summary)),
                ),
            ),
        )
    }
}

/** One row of the library, with plain tiles where it has too few titles. */
@Composable
private fun CoversPreview(columns: Int, titleSize: Int) {
    val appGraph = LocalContext.current.appGraph
    val titles by produceState(initialValue = emptyList<Pair<String, EntryCover>>()) {
        value = withIOContext {
            val anime = appGraph.getLibraryAnime.await()
                .map { it.anime }
                .distinctBy { it.id }
                .take(MAX_COLUMNS)
                .map { it.title to it.asAnimeCover() }
            val manga = appGraph.getLibraryManga.await()
                .map { it.manga }
                .distinctBy { it.id }
                .take(MAX_COLUMNS)
                .map { it.title to it.asMangaCover() }
            anime + manga
        }
    }
    val fitting = (LocalConfiguration.current.screenWidthDp / 132).coerceIn(1, MAX_COLUMNS)
    val count = if (columns > 0) columns else fitting

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(CommonEntryItemDefaults.GridHorizontalSpacer),
    ) {
        repeat(count) { index ->
            Box(modifier = Modifier.weight(1f)) {
                val entry = titles.getOrNull(index)
                if (entry != null) {
                    EntryCompactGridItem(
                        coverData = entry.second,
                        title = entry.first,
                        titleSize = titleSize,
                        onClick = {},
                        onLongClick = {},
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .padding(GridItemPadding)
                            .fillMaxWidth()
                            .aspectRatio(2f / 3f)
                            .clip(RoundedCornerShape(LocalCoverCorner.current))
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                    )
                }
            }
        }
    }
}

private const val MAX_COLUMNS = 10
