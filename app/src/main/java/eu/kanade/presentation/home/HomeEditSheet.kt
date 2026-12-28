package eu.kanade.presentation.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.PlaylistPlay
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import eu.kanade.domain.ui.model.HomeSection
import eu.kanade.domain.ui.model.HomeSectionChoice
import eu.kanade.domain.ui.model.move
import eu.kanade.domain.ui.model.parseHomeSections
import eu.kanade.presentation.components.AdaptiveSheet
import eu.kanade.presentation.more.settings.widget.groupedRowPadding
import eu.kanade.presentation.more.settings.widget.groupedRowShape
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.DragHandle
import sh.calvin.reorderable.ReorderableCollectionItemScope
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/** Chooses what Home shows and in which order. Every change is there at once. */
@Composable
internal fun HomeEditSheet(
    sections: List<HomeSectionChoice>,
    onChange: (List<HomeSectionChoice>) -> Unit,
    onReset: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    // Kept here as well, because a row that is dragged can't wait until its new place is saved
    var choices by remember { mutableStateOf(sections) }
    fun change(changed: List<HomeSectionChoice>) {
        choices = changed
        onChange(changed)
    }

    val listState = rememberLazyListState()
    val reorderableState = rememberReorderableLazyListState(listState) { from, to ->
        change(choices.move(from.index, offset = to.index - from.index))
    }

    AdaptiveSheet(onDismissRequest = onDismissRequest) {
        Column(modifier = Modifier.padding(top = 20.dp)) {
            Row(
                modifier = Modifier.padding(start = 24.dp, end = 16.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(TLMR.strings.home_edit),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(TLMR.strings.home_edit_drag),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                FilledTonalButton(
                    onClick = {
                        choices = parseHomeSections("")
                        onReset()
                    },
                ) {
                    Text(text = stringResource(MR.strings.action_reset))
                }
            }
            LazyColumn(
                modifier = Modifier.weight(1f, fill = false),
                state = listState,
                contentPadding = PaddingValues(bottom = 20.dp),
            ) {
                itemsIndexed(items = choices, key = { _, choice -> choice.section.name }) { index, choice ->
                    ReorderableItem(reorderableState, key = choice.section.name) {
                        SectionRow(
                            choice = choice,
                            shape = groupedRowShape(isFirst = index == 0, isLast = index == choices.lastIndex),
                            onChangeShown = { isShown ->
                                change(choices.map { if (it == choice) it.copy(isShown = isShown) else it })
                            },
                            onMove = { offset -> change(choices.move(index, offset)) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReorderableCollectionItemScope.SectionRow(
    choice: HomeSectionChoice,
    shape: Shape,
    onChangeShown: (Boolean) -> Unit,
    onMove: (offset: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val title = stringResource(choice.section.titleRes)
    // The order can be changed without dragging by a screen reader
    val moveUp = stringResource(TLMR.strings.home_edit_move_up, title)
    val moveDown = stringResource(TLMR.strings.home_edit_move_down, title)
    val moveActions = listOf(moveUp to -1, moveDown to 1).map { (label, offset) ->
        CustomAccessibilityAction(label) {
            onMove(offset)
            true
        }
    }
    Surface(
        modifier = modifier
            .groupedRowPadding()
            .fillMaxWidth(),
        shape = shape,
        color = colors.surfaceContainerHighest,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = MaterialSymbols.Rounded.DragHandle,
                contentDescription = null,
                modifier = Modifier
                    .draggableHandle()
                    .padding(start = 12.dp, top = 14.dp, end = 12.dp, bottom = 14.dp),
                tint = colors.onSurfaceVariant,
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .toggleable(value = choice.isShown, role = Role.Switch, onValueChange = onChangeShown)
                    .semantics { customActions = moveActions }
                    .heightIn(min = 52.dp)
                    .padding(end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (choice.isShown) colors.primary else colors.surfaceContainerHigh,
                    contentColor = if (choice.isShown) colors.onPrimary else colors.onSurfaceVariant,
                ) {
                    Box(modifier = Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = choice.section.icon,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Text(
                    text = title,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall,
                    color = if (choice.isShown) colors.onSurface else colors.onSurfaceVariant,
                )
                Switch(checked = choice.isShown, onCheckedChange = null)
            }
        }
    }
}

internal val HomeSection.icon: ImageVector
    get() = when (this) {
        HomeSection.KeepGoing -> Icons.Outlined.PlayCircle
        HomeSection.NewEpisodes -> Icons.Outlined.VideoLibrary
        HomeSection.NewChapters -> Icons.AutoMirrored.Outlined.MenuBook
        HomeSection.LibraryUpdates -> Icons.AutoMirrored.Outlined.PlaylistPlay
        HomeSection.History -> Icons.Outlined.History
        HomeSection.TrendingAnime -> Icons.AutoMirrored.Outlined.TrendingUp
        HomeSection.Calendar -> Icons.Outlined.CalendarMonth
        HomeSection.Suggestions -> Icons.Outlined.AutoAwesome
        HomeSection.ComingSoon -> Icons.Outlined.Schedule
        HomeSection.TrendingManga -> Icons.Outlined.LocalFireDepartment
    }
