package eu.kanade.presentation.category.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import eu.kanade.presentation.components.DraggableRow
import eu.kanade.presentation.components.RowSheet
import eu.kanade.presentation.components.SheetRow
import eu.kanade.presentation.more.settings.widget.groupedRowShape
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Delete
import mihon.icons.materialsymbols.rounded.Edit
import mihon.icons.materialsymbols.rounded.MoreVert
import mihon.icons.materialsymbols.rounded.Visibility
import mihon.icons.materialsymbols.rounded.VisibilityOff
import sh.calvin.reorderable.ReorderableCollectionItemScope
import tachiyomi.domain.category.model.Category
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource

/** @param titleCount how many titles are in the category, or null while that isn't known. */
@Composable
fun ReorderableCollectionItemScope.CategoryListItem(
    category: Category,
    titleCount: Int?,
    shape: Shape,
    onRename: () -> Unit,
    onHide: () -> Unit,
    onToggleSecret: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showActions by remember { mutableStateOf(false) }
    val details = categoryDetails(category, titleCount)

    DraggableRow(
        title = category.name,
        subtitle = details,
        shape = shape,
        onClick = onRename,
        modifier = modifier,
    ) {
        IconButton(onClick = { showActions = true }) {
            Icon(
                imageVector = MaterialSymbols.Rounded.MoreVert,
                contentDescription = stringResource(TLMR.strings.downloads_more_actions),
            )
        }
    }

    if (showActions) {
        CategorySheet(
            category = category,
            details = details,
            onRename = onRename,
            onHide = onHide,
            onToggleSecret = onToggleSecret,
            onDelete = onDelete,
            onDismissRequest = { showActions = false },
        )
    }
}

@Composable
private fun categoryDetails(category: Category, titleCount: Int?): String {
    return listOfNotNull(
        titleCount?.let { pluralStringResource(TLMR.plurals.downloads_title_count, it, it) },
        stringResource(TLMR.strings.category_hidden).takeIf { category.hidden },
        stringResource(TLMR.strings.category_secret).takeIf { category.secret },
    ).joinToString(" • ")
}

@Composable
private fun CategorySheet(
    category: Category,
    details: String,
    onRename: () -> Unit,
    onHide: () -> Unit,
    onToggleSecret: () -> Unit,
    onDelete: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    RowSheet(title = category.name, subtitle = details, onDismissRequest = onDismissRequest) {
        SheetRow(
            icon = MaterialSymbols.Rounded.Edit,
            title = stringResource(MR.strings.action_rename_category),
            shape = groupedRowShape(isFirst = true, isLast = false),
            onClick = {
                onDismissRequest()
                onRename()
            },
        )
        SheetRow(
            icon = if (category.hidden) MaterialSymbols.Rounded.Visibility else MaterialSymbols.Rounded.VisibilityOff,
            title = if (category.hidden) {
                stringResource(TLMR.strings.category_unhide)
            } else {
                stringResource(AYMR.strings.action_hide)
            },
            shape = groupedRowShape(isFirst = false, isLast = false),
            onClick = {
                onDismissRequest()
                onHide()
            },
        )
        SheetRow(
            icon = if (category.secret) Icons.Outlined.LockOpen else Icons.Outlined.Lock,
            title = if (category.secret) {
                stringResource(TLMR.strings.action_make_category_not_secret)
            } else {
                stringResource(TLMR.strings.action_make_category_secret)
            },
            shape = groupedRowShape(isFirst = false, isLast = false),
            onClick = {
                onDismissRequest()
                onToggleSecret()
            },
        )
        SheetRow(
            icon = MaterialSymbols.Rounded.Delete,
            title = stringResource(MR.strings.action_delete),
            shape = groupedRowShape(isFirst = false, isLast = true),
            onClick = {
                onDismissRequest()
                onDelete()
            },
        )
    }
}
