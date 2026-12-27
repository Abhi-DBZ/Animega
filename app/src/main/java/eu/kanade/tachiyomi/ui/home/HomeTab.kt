package eu.kanade.tachiyomi.ui.home

import androidx.compose.runtime.Composable
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.home.HomeFeedScreen

@Composable
fun HomeTab() {
    HomeFeedScreen(screenModel = metroViewModel<HomeFeedScreenModel>())
}
