package eu.kanade.presentation.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.imeAnimationTarget
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalLayoutDirection

/** Lets the last results of a search be scrolled out from behind the keyboard. */
@Composable
internal fun PaddingValues.aboveKeyboard(): PaddingValues {
    val layoutDirection = LocalLayoutDirection.current
    val keyboard = WindowInsets.imeAnimationTarget.asPaddingValues().calculateBottomPadding()
    return PaddingValues(
        start = calculateStartPadding(layoutDirection),
        top = calculateTopPadding(),
        end = calculateEndPadding(layoutDirection),
        bottom = maxOf(calculateBottomPadding(), keyboard),
    )
}
