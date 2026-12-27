package eu.kanade.tachiyomi.ui.browse

import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.components.TabbedScreen
import eu.kanade.tachiyomi.ui.browse.anime.migration.sources.migrateAnimeSourceTab
import eu.kanade.tachiyomi.ui.browse.manga.migration.sources.migrateMangaSourceTab
import mihon.core.navigation.LocalNavigator
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR

/** The sources that titles can be moved away from. Opens with those for [anime] or else for manga. */
@Composable
fun MigrationSourcesScreen(anime: Boolean) {
    val navigator = LocalNavigator.current
    val tabs = listOf(
        migrateAnimeSourceTab().copy(titleRes = AYMR.strings.label_anime, navigateUp = navigator::pop),
        migrateMangaSourceTab().copy(titleRes = AYMR.strings.label_manga, navigateUp = navigator::pop),
    )
    TabbedScreen(
        titleRes = MR.strings.label_migration,
        tabs = tabs,
        state = rememberPagerState(initialPage = if (anime) 0 else 1) { tabs.size },
        segmentedTabs = true,
        feedScreenModel = metroViewModel(),
    )
}
