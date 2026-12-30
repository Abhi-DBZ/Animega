package eu.kanade.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import eu.kanade.domain.ui.model.BarStyle

/**
 * What the open library can do, for the bar with the main tabs to show.
 *
 * @property isSearching the text field for the search is open, which takes the place of the bar.
 */
internal class BarTools(
    val isSearching: Boolean,
    val hasActiveFilters: Boolean,
    val onSearch: () -> Unit,
    val onClickFilter: () -> Unit,
    val menu: @Composable () -> Unit,
)

/** Takes the tools from the open page to the bar, which is outside of it. */
@Stable
internal class BarToolsHost(val style: BarStyle) {

    private val entries = mutableStateListOf<Pair<Any, BarTools>>()

    /** Two pages are there for a moment while one slides away, the newer one counts. */
    val tools: BarTools? get() = entries.lastOrNull()?.second

    fun put(owner: Any, tools: BarTools) {
        val index = entries.indexOfFirst { it.first === owner }
        if (index >= 0) entries[index] = owner to tools else entries.add(owner to tools)
    }

    fun remove(owner: Any) {
        entries.removeAll { it.first === owner }
    }
}

/** Null where the page has to show its tools on its own. */
internal val LocalBarToolsHost = staticCompositionLocalOf<BarToolsHost?> { null }

@Composable
internal fun ProvideBarTools(host: BarToolsHost, tools: BarTools) {
    val owner = remember { Any() }
    SideEffect { host.put(owner, tools) }
    DisposableEffect(host) {
        onDispose { host.remove(owner) }
    }
}
