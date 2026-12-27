package tachiyomi.presentation.core.components.material

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

/** The look every menu in the app shares. */
object PopupMenuDefaults {
    val shape: Shape = RoundedCornerShape(20.dp)

    val containerColor: Color
        @Composable get() = MaterialTheme.colorScheme.surfaceContainerHigh
}

/** Material's dropdown menu with the app's own shape and colour. */
@Composable
fun PopupMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset.Zero,
    content: @Composable ColumnScope.() -> Unit,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        offset = offset,
        shape = PopupMenuDefaults.shape,
        containerColor = PopupMenuDefaults.containerColor,
        content = content,
    )
}
