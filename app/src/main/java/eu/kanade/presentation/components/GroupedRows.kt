package eu.kanade.presentation.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.StringResource
import eu.kanade.presentation.more.settings.widget.PreferenceCard
import eu.kanade.presentation.more.settings.widget.groupedRowPadding
import eu.kanade.presentation.more.settings.widget.groupedRowShape
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.DragHandle
import sh.calvin.reorderable.ReorderableCollectionItemScope
import tachiyomi.core.common.preference.Preference
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

/** A sheet with a title and rows such as [SheetRow] below it. */
@Composable
internal fun RowSheet(
    title: String,
    onDismissRequest: () -> Unit,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    AdaptiveSheet(onDismissRequest = onDismissRequest, modifier = modifier) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(vertical = 20.dp),
        ) {
            SheetTitle(title = title, subtitle = subtitle)
            content()
        }
    }
}

@Composable
internal fun SheetTitle(title: String, modifier: Modifier = Modifier, subtitle: String? = null) {
    Column(modifier = modifier.padding(start = 24.dp, end = 24.dp, bottom = 14.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** A row in a sheet. Rows below each other form a group by their [shape]. */
@Composable
internal fun SheetRow(
    title: String,
    shape: Shape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    subtitle: String? = null,
    isSelected: Boolean = false,
    role: Role = Role.Button,
    minHeight: Dp = 54.dp,
    trailing: @Composable (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier
            .groupedRowPadding()
            .fillMaxWidth(),
        shape = shape,
        color = if (isSelected) colors.primaryContainer else colors.surfaceContainerHighest,
        contentColor = if (isSelected) colors.onPrimaryContainer else colors.onSurface,
    ) {
        Row(
            modifier = Modifier
                .semantics {
                    when (role) {
                        Role.RadioButton -> selected = isSelected
                        Role.Checkbox -> toggleableState = ToggleableState(isSelected)
                    }
                }
                .clickable(role = role, onClick = onClick)
                .heightIn(min = minHeight)
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) Icon(imageVector = icon, contentDescription = null)
            RowText(title = title, subtitle = subtitle, modifier = Modifier.weight(1f))
            trailing?.invoke()
        }
    }
}

/** A row that turns something on or off. */
@Composable
internal fun SwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    shape: Shape,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    minHeight: Dp = 48.dp,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier
            .groupedRowPadding()
            .fillMaxWidth(),
        shape = shape,
        color = colors.surfaceContainerHighest,
        contentColor = colors.onSurface,
    ) {
        Row(
            modifier = Modifier
                .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
                .heightIn(min = minHeight)
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RowText(title = title, subtitle = null, modifier = Modifier.weight(1f))
            Switch(checked = checked, onCheckedChange = null, enabled = enabled)
        }
    }
}

/** Switches below each other, as one group. */
@Composable
internal fun SwitchRows(rows: List<Pair<StringResource, Preference<Boolean>>>) {
    Column(modifier = Modifier.padding(vertical = 6.dp)) {
        rows.forEachIndexed { index, (titleRes, preference) ->
            key(titleRes) {
                val checked by preference.collectAsState()
                SwitchRow(
                    title = stringResource(titleRes),
                    checked = checked,
                    onCheckedChange = preference::set,
                    shape = groupedRowShape(isFirst = index == 0, isLast = index == rows.lastIndex),
                )
            }
        }
    }
}

/** A row in a list that is put in order by hand. */
@Composable
internal fun ReorderableCollectionItemScope.DraggableRow(
    title: String,
    shape: Shape,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    onDragStopped: () -> Unit = {},
    leading: @Composable (() -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit,
) {
    PreferenceCard(shape = shape, modifier = modifier) {
        Row(
            modifier = Modifier
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .heightIn(min = 60.dp)
                .padding(end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = MaterialSymbols.Rounded.DragHandle,
                contentDescription = null,
                modifier = Modifier
                    .draggableHandle(onDragStopped = onDragStopped)
                    .padding(16.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (leading != null) {
                leading()
                Spacer(modifier = Modifier.width(14.dp))
            }
            RowText(
                title = title,
                subtitle = subtitle,
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 8.dp),
            )
            trailing()
        }
    }
}

@Composable
internal fun RowText(
    title: String,
    subtitle: String?,
    modifier: Modifier = Modifier,
    subtitleMaxLines: Int = 1,
) {
    Column(modifier = modifier) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (!subtitle.isNullOrEmpty()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = LocalContentColor.current.copy(alpha = 0.7f),
                maxLines = subtitleMaxLines,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
