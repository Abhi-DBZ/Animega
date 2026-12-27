package eu.kanade.tachiyomi.ui.download

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Download
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.result.LocalResultEventBus
import eu.kanade.tachiyomi.ui.home.TabEvent
import mihon.core.navigation.LocalNavigator
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.screens.EmptyScreenAction

/** The empty download queue, with a way to the library to fill it. */
@Composable
internal fun NoDownloadsScreen(isAnime: Boolean, modifier: Modifier = Modifier) {
    val navigator = LocalNavigator.current
    val resultEventBus = LocalResultEventBus.current
    EmptyScreen(
        stringRes = TLMR.strings.empty_downloads_message,
        modifier = modifier,
        actions = listOf(
            EmptyScreenAction(
                stringRes = TLMR.strings.empty_downloads_action,
                icon = Icons.Outlined.CollectionsBookmark,
                onClick = {
                    navigator.popToRoot()
                    resultEventBus.sendResult<TabEvent>(
                        if (isAnime) TabEvent.AnimeLibrary() else TabEvent.MangaLibrary(),
                    )
                },
            ),
        ),
        icon = Icons.Outlined.Download,
        heading = MR.strings.information_no_downloads,
    )
}
