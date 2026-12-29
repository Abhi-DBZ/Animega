package mihon.feature.migration.config.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.StringResource
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.DraggableRow
import eu.kanade.presentation.components.RowText
import eu.kanade.presentation.more.settings.widget.PreferenceCard
import eu.kanade.presentation.more.settings.widget.PrefsHorizontalPadding
import eu.kanade.presentation.more.settings.widget.groupedRowShape
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.FastScrollLazyColumn
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.accent

internal data class MigrationSourceOption(
    val id: Long,
    val name: String,
    val language: String,
    val icon: @Composable () -> Unit,
)

/**
 * The sources to look for titles in.
 *
 * @param used the ones that are searched, in that order.
 * @param onMove puts the source with the first id where the one with the second id is.
 */
@Composable
internal fun MigrationSourcePicker(
    used: List<MigrationSourceOption>,
    unused: List<MigrationSourceOption>,
    navigateUp: () -> Unit,
    onToggle: (Long) -> Unit,
    onMove: (Long, Long) -> Unit,
    onSelectEnabled: () -> Unit,
    onSelectPinned: () -> Unit,
    onSelectNone: () -> Unit,
    onContinue: () -> Unit,
) {
    Scaffold(
        topBar = { scrollBehavior ->
            AppBar(
                title = stringResource(TLMR.strings.migration_sources_title),
                subtitle = stringResource(TLMR.strings.migration_sources_count, used.size, used.size + unused.size),
                navigateUp = navigateUp,
                scrollBehavior = scrollBehavior,
            )
        },
        bottomBar = { ContinueButton(onContinue) },
    ) { contentPadding ->
        val lazyListState = rememberLazyListState()
        val reorderableState = rememberReorderableLazyListState(lazyListState) { from, to ->
            // The headings have texts as keys, and only the sources that are searched have an order
            val fromId = from.key as? Long
            val toId = to.key as? Long
            if (fromId != null && toId != null && used.any { it.id == toId }) onMove(fromId, toId)
        }

        FastScrollLazyColumn(state = lazyListState, contentPadding = contentPadding) {
            item(key = "select") {
                Row(
                    modifier = Modifier.padding(horizontal = PrefsHorizontalPadding),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SelectChip(MR.strings.all, onSelectEnabled)
                    SelectChip(MR.strings.pinned_sources, onSelectPinned)
                    SelectChip(MR.strings.none, onSelectNone)
                }
            }
            if (used.isNotEmpty()) {
                item(key = "used") { Heading(TLMR.strings.migration_sources_used) }
            }
            itemsIndexed(items = used, key = { _, source -> source.id }) { index, source ->
                ReorderableItem(reorderableState, key = source.id) {
                    DraggableRow(
                        title = source.name,
                        subtitle = source.language,
                        shape = groupedRowShape(isFirst = index == 0, isLast = index == used.lastIndex),
                        onClick = { onToggle(source.id) },
                        leading = source.icon,
                    ) {
                        Checkbox(checked = true, onCheckedChange = { onToggle(source.id) })
                    }
                }
            }
            if (unused.isNotEmpty()) {
                item(key = "unused") { Heading(TLMR.strings.migration_sources_unused) }
            }
            itemsIndexed(items = unused, key = { _, source -> source.id }) { index, source ->
                UnusedSource(
                    source = source,
                    isFirst = index == 0,
                    isLast = index == unused.lastIndex,
                    onClick = { onToggle(source.id) },
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }
}

@Composable
private fun UnusedSource(
    source: MigrationSourceOption,
    isFirst: Boolean,
    isLast: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PreferenceCard(shape = groupedRowShape(isFirst = isFirst, isLast = isLast), modifier = modifier) {
        Row(
            modifier = Modifier
                .toggleable(value = false, role = Role.Checkbox, onValueChange = { onClick() })
                .heightIn(min = 60.dp)
                .padding(start = 16.dp, end = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            source.icon()
            RowText(
                title = source.name,
                subtitle = source.language,
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 8.dp),
            )
            Checkbox(checked = false, onCheckedChange = null)
        }
    }
}

@Composable
private fun SelectChip(label: StringResource, onClick: () -> Unit) {
    SuggestionChip(onClick = onClick, label = { Text(text = stringResource(label)) }, shape = CircleShape)
}

@Composable
private fun Heading(text: StringResource) {
    Text(
        text = stringResource(text),
        modifier = Modifier.padding(start = PrefsHorizontalPadding + 4.dp, top = 16.dp, bottom = 8.dp),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.accent,
    )
}

@Composable
private fun ContinueButton(onClick: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.background) {
        Button(
            onClick = onClick,
            modifier = Modifier
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .fillMaxWidth()
                .heightIn(min = 50.dp),
        ) {
            Text(text = stringResource(MR.strings.migrationConfigScreen_continueButtonText))
        }
    }
}
