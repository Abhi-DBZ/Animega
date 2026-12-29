package eu.kanade.presentation.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import tachiyomi.presentation.core.theme.accent

val AppSnackbarShape = RoundedCornerShape(20.dp)

/** Shows the short messages of a screen in the theme's own colours instead of inverted ones. */
@Composable
fun AppSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
    snackbar: @Composable (SnackbarData) -> Unit = { AppSnackbar(it) },
) {
    SnackbarHost(hostState = hostState, modifier = modifier, snackbar = snackbar)
}

@Composable
fun AppSnackbar(data: SnackbarData, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Snackbar(
        snackbarData = data,
        modifier = modifier,
        shape = AppSnackbarShape,
        containerColor = colors.surfaceContainerHighest,
        contentColor = colors.onSurface,
        actionColor = colors.accent,
        actionContentColor = colors.accent,
        dismissActionContentColor = colors.onSurfaceVariant,
    )
}
