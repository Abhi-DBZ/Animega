package eu.kanade.presentation.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imeAnimationTarget
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.onConsumedWindowInsetsChanged
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.browse.components.FloatingBar
import eu.kanade.presentation.browse.components.SourceActionBarHeight
import kotlinx.coroutines.flow.drop
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Close
import mihon.icons.materialsymbols.rounded.Search
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.accent
import tachiyomi.presentation.core.util.clearFocusOnSoftKeyboardHide
import tachiyomi.presentation.core.util.runOnEnterKeyPressed
import tachiyomi.presentation.core.util.showSoftKeyboard

/**
 * Floats over a list at the bottom, where the thumb reaches it, and above the keyboard while that is open. The button
 * for the search grows into a text field and shrinks back again.
 *
 * @param searchQuery the text field is open unless it's null. A page made for searching passes a text from the start.
 * @param onSearch called with the text when the search key of the keyboard is pressed.
 * @param onClose for the arrow in the text field, which is left out without it.
 * @param opensKeyboard whether a text field that opens empty is there to be typed in right away.
 * @param sideButton stays next to the bar while searching.
 * @param actions next to the button for the search. They make way for the text field.
 */
@Composable
internal fun FloatingSearchBar(
    searchQuery: String?,
    onSearchQueryChange: (String?) -> Unit,
    modifier: Modifier = Modifier,
    onSearch: (String) -> Unit = {},
    onClose: (() -> Unit)? = { onSearchQueryChange(null) },
    placeholder: String = stringResource(MR.strings.action_search_hint),
    opensKeyboard: Boolean = true,
    sideButton: @Composable () -> Unit = {},
    actions: (@Composable RowScope.() -> Unit)? = null,
) {
    // Lets the button grow on a page that opens with its search too
    var hasAppeared by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { hasAppeared = true }

    Row(
        modifier = modifier
            // Always the same width, so the page isn't laid out again while the button grows
            .fillMaxWidth()
            // The page keeps the bar off the navigation bar already
            .consumeWindowInsets(WindowInsets.navigationBars)
            .aboveKeyboard()
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FloatingBar(modifier = Modifier.weight(1f, fill = false)) {
            AnimatedContent(
                targetState = searchQuery != null && hasAppeared,
                transitionSpec = {
                    val content = fadeIn(tween(durationMillis = 120, delayMillis = 30)) togetherWith
                        fadeOut(tween(durationMillis = 60))
                    content using SizeTransform { _, _ ->
                        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = SEARCH_STIFFNESS)
                    }
                },
                contentAlignment = Alignment.CenterStart,
                label = "floating_search",
            ) { isSearching ->
                if (isSearching) {
                    Row(
                        modifier = Modifier
                            .height(SourceActionBarHeight)
                            .widthIn(max = MaxSearchWidth)
                            .fillMaxWidth()
                            .padding(start = if (onClose != null) 6.dp else 20.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SearchField(
                            query = searchQuery,
                            onQueryChange = onSearchQueryChange,
                            onSearch = onSearch,
                            onClose = onClose,
                            placeholder = placeholder,
                            opensKeyboard = opensKeyboard,
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .height(SourceActionBarHeight)
                            // Makes a circle of the button on its own
                            .padding(horizontal = if (actions != null) 6.dp else 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(
                                imageVector = MaterialSymbols.Rounded.Search,
                                contentDescription = stringResource(MR.strings.action_search),
                            )
                        }
                        actions?.invoke(this)
                    }
                }
            }
        }
        sideButton()
    }
}

// The query is null while the field goes away
@Composable
private fun RowScope.SearchField(
    query: String?,
    onQueryChange: (String?) -> Unit,
    onSearch: (String) -> Unit,
    onClose: (() -> Unit)?,
    placeholder: String,
    opensKeyboard: Boolean,
) {
    val state = rememberTextFieldState(query.orEmpty())
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    val currentOnQueryChange by rememberUpdatedState(onQueryChange)
    val isOpen by rememberUpdatedState(query != null)
    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }
            .drop(1)
            .collect { if (isOpen) currentOnQueryChange(it) }
    }
    LaunchedEffect(query) {
        if (query == null) {
            // Lets the keyboard go along with the field, not after it
            focusManager.clearFocus()
        } else if (query != state.text.toString()) {
            // Another page can start a search too
            state.setTextAndPlaceCursorAtEnd(query)
        }
    }
    // Nothing was searched for, so going back once is enough. A page made for searching keeps its field
    val closeIfEmpty = { if (isOpen && state.text.isBlank()) currentOnQueryChange(null) }
    val search = {
        val text = state.text.toString()
        if (text.isNotBlank()) onSearch(text)
        focusManager.clearFocus()
        closeIfEmpty()
    }

    if (onClose != null) {
        IconButton(onClick = onClose) { UpIcon() }
    }
    val textStyle = MaterialTheme.typography.bodyLarge
    BasicTextField(
        state = state,
        modifier = Modifier
            .weight(1f)
            .focusRequester(focusRequester)
            .runOnEnterKeyPressed(action = search)
            .showSoftKeyboard(remember { opensKeyboard && query.isNullOrEmpty() })
            .clearFocusOnSoftKeyboardHide(onFocusCleared = closeIfEmpty),
        textStyle = textStyle.copy(color = MaterialTheme.colorScheme.onSurface),
        lineLimits = TextFieldLineLimits.SingleLine,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        onKeyboardAction = { search() },
        cursorBrush = SolidColor(MaterialTheme.colorScheme.accent),
        decorator = { field ->
            Box(contentAlignment = Alignment.CenterStart) {
                if (state.text.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = textStyle,
                    )
                }
                field()
            }
        },
    )
    if (state.text.isNotEmpty()) {
        IconButton(
            onClick = {
                state.clearText()
                focusRequester.requestFocus()
            },
        ) {
            Icon(
                imageVector = MaterialSymbols.Rounded.Close,
                contentDescription = stringResource(MR.strings.action_reset),
            )
        }
    }
}

/** Keeps the status bar readable on a page without a toolbar. */
@Composable
internal fun StatusBarBackground() {
    Spacer(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsTopHeight(TopAppBarDefaults.windowInsets),
    )
}

/**
 * Follows the keyboard. The room for it is taken in one step and the bar only moves within, as a page that is laid out
 * again for every frame of the keyboard stutters.
 */
@Composable
private fun Modifier.aboveKeyboard(): Modifier {
    val keyboard = WindowInsets.ime
    val keyboardTarget = WindowInsets.imeAnimationTarget
    var consumed by remember { mutableStateOf(WindowInsets(0)) }
    return this
        .onConsumedWindowInsetsChanged { consumed = it }
        .windowInsetsPadding(keyboardTarget)
        .offset {
            val covered = consumed.getBottom(this)
            val room = (keyboard.getBottom(this) - covered).coerceAtLeast(0)
            val targetRoom = (keyboardTarget.getBottom(this) - covered).coerceAtLeast(0)
            IntOffset(x = 0, y = targetRoom - room)
        }
}

private val MaxSearchWidth = 480.dp
private const val SEARCH_STIFFNESS = 800f
