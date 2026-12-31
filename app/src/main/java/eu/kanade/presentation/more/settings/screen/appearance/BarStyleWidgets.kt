package eu.kanade.presentation.more.settings.screen.appearance

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import eu.kanade.domain.ui.model.BarStyle
import eu.kanade.domain.ui.model.BarTab
import eu.kanade.tachiyomi.ui.home.TopLevelRoute
import mihon.app.di.appGraph
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Check
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.accent
import tachiyomi.presentation.core.util.collectAsState

/** The chosen style with everything else that is set for the bar. */
@Composable
internal fun ChosenBarPreview() {
    val context = LocalContext.current
    val preferences = remember(context) { context.appGraph.uiPreferences }
    val style by preferences.barStyle.collectAsState()
    val hasGlass by preferences.barHasGlass.collectAsState()

    Column(modifier = Modifier.padding(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 8.dp)) {
        BarStylePicture(
            style = style,
            hasGlass = hasGlass,
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .clip(RoundedCornerShape(22.dp))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp)),
        )
        Text(
            text = stringResource(style.summaryRes),
            modifier = Modifier.padding(start = 4.dp, top = 8.dp, end = 4.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
            minLines = 2,
        )
    }
}

/** The chosen style next to the title of its page. */
@Composable
internal fun ChosenBarThumbnail() {
    val context = LocalContext.current
    val style by remember(context) { context.appGraph.uiPreferences.barStyle }.collectAsState()
    BarStylePicture(
        style = style,
        modifier = Modifier
            .size(width = 112.dp, height = 66.dp)
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
    )
}

@Composable
internal fun BarStylePicker(value: BarStyle, onChange: (BarStyle) -> Unit) {
    Column(
        modifier = Modifier
            .padding(12.dp)
            .selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        BarStyle.entries.chunked(2).fastForEach { styles ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                styles.fastForEach { style ->
                    BarStyleOption(
                        style = style,
                        isSelected = style == value,
                        onClick = { onChange(style) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (styles.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun BarStyleOption(
    style: BarStyle,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick),
    ) {
        BarStylePicture(
            style = style,
            isFolded = style == BarStyle.FOLDING,
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp)
                .clip(shape)
                .border(
                    width = if (isSelected) 2.dp else 1.dp,
                    color = if (isSelected) colors.accent else colors.outlineVariant,
                    shape = shape,
                ),
        )
        Row(
            modifier = Modifier.padding(start = 6.dp, top = 6.dp, end = 6.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(style.titleRes),
                modifier = Modifier.weight(1f),
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium,
            )
            if (isSelected) {
                Icon(
                    imageVector = MaterialSymbols.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = colors.accent,
                )
            }
        }
    }
}

@Composable
internal fun BarTabsPicker(shown: List<TopLevelRoute>, onToggle: (BarTab) -> Unit) {
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        BarTab.entries.fastForEach { tab ->
            val isShown = tab.route in shown
            val options = tab.route.options(isSelected = isShown)
            val iconModifier = Modifier.size(FilterChipDefaults.IconSize)
            FilterChip(
                selected = isShown,
                onClick = { onToggle(tab) },
                label = { Text(text = options.title) },
                enabled = !tab.isFixed,
                leadingIcon = {
                    Icon(painter = options.icon, contentDescription = null, modifier = iconModifier)
                },
                trailingIcon = if (tab.isFixed) {
                    { Icon(imageVector = Icons.Outlined.Lock, contentDescription = null, modifier = iconModifier) }
                } else {
                    null
                },
            )
        }
    }
}
