package eu.kanade.presentation.more.settings.screen.player.custombutton.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import eu.kanade.presentation.components.DraggableRow
import sh.calvin.reorderable.ReorderableCollectionItemScope
import tachiyomi.domain.custombuttons.model.CustomButton
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun ReorderableCollectionItemScope.CustomButtonListItem(
    customButton: CustomButton,
    isFavorite: Boolean,
    shape: Shape,
    onTogglePrimary: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DraggableRow(
        title = customButton.name,
        subtitle = customButton.content,
        shape = shape,
        onClick = onEdit,
        modifier = modifier,
    ) {
        IconButton(onClick = onTogglePrimary) {
            Icon(
                imageVector = if (isFavorite) Icons.Outlined.Star else Icons.Outlined.StarOutline,
                tint = StarColor,
                contentDescription = stringResource(TLMR.strings.custom_button_primary),
            )
        }
        IconButton(onClick = onDelete) {
            Icon(
                imageVector = Icons.Outlined.Delete,
                contentDescription = stringResource(MR.strings.action_delete),
            )
        }
    }
}

private val StarColor = Color(0xFFFDD835)
