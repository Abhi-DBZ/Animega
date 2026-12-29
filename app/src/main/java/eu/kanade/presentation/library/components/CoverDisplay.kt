package eu.kanade.presentation.library.components

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import mihon.app.di.appGraph
import tachiyomi.core.common.preference.Preference
import tachiyomi.domain.library.service.LibraryPreferences

/** The corners of covers in a grid, as the user set them. */
internal val LocalCoverCorner = compositionLocalOf { LibraryPreferences.DEFAULT_COVER_CORNER.dp }

/** How many covers are next to each other the way the phone is held, 0 for as many as fit. */
@Composable
internal fun coverColumnsPreference(): Preference<Int> {
    val preferences = LocalContext.current.appGraph.libraryPreferences
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    return if (isLandscape) preferences.landscapeColumns else preferences.portraitColumns
}
