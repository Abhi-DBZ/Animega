package eu.kanade.presentation.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import eu.kanade.domain.ui.model.HomeSectionChoice
import eu.kanade.domain.ui.model.move
import eu.kanade.presentation.components.AdaptiveSheet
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
    AdaptiveSheet(onDismissRequest = onDismissRequest) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(vertical = 20.dp),
        ) {
            Text(
                text = stringResource(TLMR.strings.home_edit),
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 12.dp),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            sections.forEachIndexed { index, choice ->
                SectionRow(
                    choice = choice,
                    onChangeShown = { isShown ->
                        onChange(sections.map { if (it == choice) it.copy(isShown = isShown) else it })
                    },
                    onMoveUp = { onChange(sections.move(index, offset = -1)) }.takeIf { index > 0 },
                    onMoveDown = { onChange(sections.move(index, offset = 1)) }.takeIf { index < sections.lastIndex },
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, top = 12.dp, end = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            ) {
                TextButton(onClick = onReset) {
                    Text(text = stringResource(MR.strings.action_reset))
                }
                Button(onClick = onDismissRequest) {
                    Text(text = stringResource(MR.strings.action_ok))
                }
            }
        }
    }
}

@Composable
private fun SectionRow(
    choice: HomeSectionChoice,
    onChangeShown: (Boolean) -> Unit,
    onMoveUp: (() -> Unit)?,
    onMoveDown: (() -> Unit)?,
) {
    val title = stringResource(choice.section.titleRes)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = { onMoveUp?.invoke() }, enabled = onMoveUp != null) {
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowUp,
                contentDescription = stringResource(TLMR.strings.home_edit_move_up, title),
            )
        }
        IconButton(onClick = { onMoveDown?.invoke() }, enabled = onMoveDown != null) {
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowDown,
                contentDescription = stringResource(TLMR.strings.home_edit_move_down, title),
            )
        }
        Row(
            modifier = Modifier
                .weight(1f)
                .toggleable(value = choice.isShown, role = Role.Switch, onValueChange = onChangeShown)
                .heightIn(min = 56.dp)
                .padding(start = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = title,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge,
            )
            Switch(checked = choice.isShown, onCheckedChange = null)
        }
    }
}
