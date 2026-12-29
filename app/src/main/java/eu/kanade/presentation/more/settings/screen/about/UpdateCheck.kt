package eu.kanade.presentation.more.settings.screen.about

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import logcat.LogPriority
import mihon.app.di.appGraph
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.Navigator
import mihon.core.navigation.NewUpdateRoute
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.release.interactor.GetApplicationRelease
import tachiyomi.i18n.MR

/** Looks for a new version of the app when the user asks for it. */
@Stable
class UpdateCheck(
    private val context: Context,
    private val navigator: Navigator,
    private val scope: CoroutineScope,
) {
    var isRunning by mutableStateOf(false)
        private set

    /** Opens the page of the new version, or says that there is none. */
    fun start() {
        if (isRunning) return
        isRunning = true
        scope.launch {
            try {
                val result = withIOContext { context.appGraph.updateChecker.checkForUpdate(forceCheck = true) }
                when (result) {
                    is GetApplicationRelease.Result.NewUpdate -> navigator.push(
                        NewUpdateRoute(
                            versionName = result.release.version,
                            changelogInfo = result.release.info,
                            releaseLink = result.release.releaseLink,
                            downloadLink = result.release.downloadLink,
                            downloadSize = result.release.downloadSize,
                        ),
                    )

                    is GetApplicationRelease.Result.NoNewUpdate -> {
                        context.toast(MR.strings.update_check_no_new_updates)
                    }

                    is GetApplicationRelease.Result.OsTooOld -> context.toast(MR.strings.update_check_eol)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                context.toast(e.message)
                logcat(LogPriority.ERROR, e)
            } finally {
                isRunning = false
            }
        }
    }
}

@Composable
fun rememberUpdateCheck(): UpdateCheck {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val scope = rememberCoroutineScope()
    return remember(context, navigator, scope) { UpdateCheck(context, navigator, scope) }
}
