package eu.kanade.tachiyomi.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.home.HomeFeedScreen
import eu.kanade.tachiyomi.ui.main.MainActivity

@Composable
fun HomeTab() {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        (context as? MainActivity)?.ready = true
    }
    HomeFeedScreen(screenModel = metroViewModel<HomeFeedScreenModel>())
}
