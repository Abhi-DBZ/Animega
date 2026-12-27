package eu.kanade.presentation.browse.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

/**
 * Opens the web page of a source by itself when it asks for a Cloudflare check, and loads the source again on the way
 * back. That happens once per visit, so a check that can't be passed doesn't keep coming back.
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
    val open = {
        isOpen = true
        onOpen()
    }
    LaunchedEffect(isNeeded) {
        if (!isNeeded) return@LaunchedEffect
        if (isOpen) {
            isOpen = false
            onRetry()
        } else if (!openedByItself) {
            openedByItself = true
            open()
        }
    }
    return open
}
