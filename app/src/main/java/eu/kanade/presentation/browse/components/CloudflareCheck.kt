package eu.kanade.presentation.browse.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

/**
 * Opens the web page of a source by itself when it asks for a Cloudflare check, and loads the source again on the way
 * back. That happens once per visit, so a check that can't be passed doesn't keep coming back.
 *
 * Loading again is tried a few times: right after coming back the list may not listen yet, and the site can take a
 * moment to accept the passed check.
 *
 * @param isNeeded whether the source just failed because of such a check.
 * @param onOpen opens the web page.
 * @param onRetry loads what failed again.
 * @return opens the web page on request, also loading again on the way back.
 */
@Composable
fun rememberCloudflareCheck(
    isNeeded: Boolean,
    onOpen: () -> Unit,
    onRetry: () -> Unit,
): () -> Unit {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    var openedByItself by rememberSaveable { mutableStateOf(false) }
    var retriesLeft by rememberSaveable { mutableIntStateOf(0) }
    val currentOnRetry by rememberUpdatedState(onRetry)
    val open = {
        isOpen = true
        openedByItself = true
        onOpen()
    }
    LaunchedEffect(isNeeded) {
        if (!isNeeded) return@LaunchedEffect
        if (isOpen) {
            isOpen = false
            retriesLeft = MAX_RETRIES
        }
        // Once it loads again the check isn't needed for now, which ends this effect
        while (retriesLeft > 0) {
            delay(RETRY_DELAY)
            retriesLeft--
            currentOnRetry()
        }
        if (!openedByItself) open()
    }
    return open
}

private const val MAX_RETRIES = 3
private val RETRY_DELAY = 700.milliseconds
