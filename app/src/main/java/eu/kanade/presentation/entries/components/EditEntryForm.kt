package eu.kanade.presentation.entries.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.TextButton
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.accent

/**
 * What the form to edit a title holds. An empty text means the original one.
 *
 * @property statusIndex which of [EntryStatusLabels] is chosen, the first one keeps the original status.
 */
@Stable
internal class EditEntryState(
    title: String,
    author: String,
    artist: String,
    description: String,
    tags: List<String>,
    statusIndex: Int,
) {
    var title by mutableStateOf(title)
    var author by mutableStateOf(author)
    var artist by mutableStateOf(artist)
    var description by mutableStateOf(description)
    var statusIndex by mutableIntStateOf(statusIndex)
    val tags = tags.toMutableStateList()

    fun changeTags(newTags: List<String>) {
        tags.clear()
        tags.addAll(newTags)
    }

    fun clearTexts() {
        title = ""
        author = ""
        artist = ""
        description = ""
    }
}

/** The texts the title comes with, shown while a field is empty. */
internal data class OriginalEntryInfo(
    val title: String,
    val author: String,
    val artist: String,
    val description: String,
)

internal val EntryStatusLabels = listOf(
    MR.strings.label_default,
    MR.strings.ongoing,
    MR.strings.completed,
    MR.strings.licensed,
    MR.strings.publishing_finished,
    MR.strings.cancelled,
    MR.strings.on_hiatus,
)

/** @param cover the anime or manga. */
@Composable
internal fun EditEntryForm(
    cover: Any,
    state: EditEntryState,
    original: OriginalEntryInfo,
    onFillFromTracker: () -> Unit,
    onResetTags: () -> Unit,
    onResetInfo: () -> Unit,
    onSave: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.safeDrawingPadding()) {
                FormBar(onSave = onSave, onDismissRequest = onDismissRequest)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    CoverRow(
                        cover = cover,
                        title = state.title.ifBlank { original.title },
                        onFillFromTracker = onFillFromTracker,
                    )
                    FormField(
                        label = stringResource(MR.strings.title),
                        value = state.title,
                        onValueChange = { state.title = it },
                        original = original.title,
                    )
                    FormField(
                        label = stringResource(MR.strings.author),
                        value = state.author,
                        onValueChange = { state.author = it },
                        original = original.author,
                    )
                    FormField(
                        label = stringResource(MR.strings.artist),
                        value = state.artist,
                        onValueChange = { state.artist = it },
                        original = original.artist,
                    )
                    FormField(
                        label = stringResource(TLMR.strings.entry_description),
                        value = state.description,
                        onValueChange = { state.description = it },
                        original = original.description,
                        minLines = 4,
                    )
                    StatusChips(selected = state.statusIndex, onSelect = { state.statusIndex = it })
                    TagChips(state = state)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onResetTags, modifier = Modifier.weight(1f)) {
                            Text(text = stringResource(TLMR.strings.reset_tags))
                        }
                        OutlinedButton(onClick = onResetInfo, modifier = Modifier.weight(1f)) {
                            Text(text = stringResource(TLMR.strings.reset_info))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FormBar(onSave: () -> Unit, onDismissRequest: () -> Unit) {
    Row(
        modifier = Modifier.padding(start = 4.dp, top = 8.dp, end = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onDismissRequest) {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = stringResource(MR.strings.action_cancel),
            )
        }
        Text(
            text = stringResource(TLMR.strings.action_edit_info),
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Button(onClick = onSave) {
            Text(text = stringResource(MR.strings.action_save))
        }
    }
}

@Composable
private fun CoverRow(cover: Any, title: String, onFillFromTracker: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        ItemCover.Book(
            data = cover,
            modifier = Modifier.width(92.dp),
            shape = RoundedCornerShape(18.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            FilledTonalButton(onClick = onFillFromTracker) {
                Text(text = stringResource(TLMR.strings.fill_from_tracker))
            }
        }
    }
}

@Composable
private fun FormField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    original: String,
    minLines: Int = 1,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FormLabel(text = label)
        TextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(text = original, maxLines = minLines, overflow = TextOverflow.Ellipsis) },
            minLines = minLines,
            shape = RoundedCornerShape(18.dp),
            colors = TextFieldDefaults.colors(
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
            ),
        )
    }
}

@Composable
private fun FormLabel(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(start = 4.dp),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.accent,
    )
}

@Composable
private fun StatusChips(selected: Int, onSelect: (Int) -> Unit) {
    Column {
        FormLabel(text = stringResource(MR.strings.status))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            EntryStatusLabels.forEachIndexed { index, label ->
                FilterChip(
                    selected = index == selected,
                    onClick = { onSelect(index) },
                    label = { Text(text = stringResource(label)) },
                    shape = CircleShape,
                )
            }
        }
    }
}

@Composable
private fun TagChips(state: EditEntryState) {
    var isAdding by remember { mutableStateOf(false) }
    val remove = stringResource(MR.strings.action_remove)
    Column {
        FormLabel(text = stringResource(TLMR.strings.tag))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            state.tags.forEachIndexed { index, tag ->
                InputChip(
                    selected = false,
                    onClick = {},
                    label = { Text(text = tag) },
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "$remove $tag",
                            modifier = Modifier
                                .size(18.dp)
                                .clickable { state.tags.removeAt(index) },
                        )
                    },
                    shape = CircleShape,
                )
            }
            AssistChip(
                onClick = { isAdding = true },
                label = { Text(text = stringResource(TLMR.strings.add_tag)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                },
                shape = CircleShape,
            )
        }
    }
    if (isAdding) {
        AddTagDialog(onDismissRequest = { isAdding = false }, onAdd = { state.tags.add(it) })
    }
}

@Composable
private fun AddTagDialog(onDismissRequest: () -> Unit, onAdd: (String) -> Unit) {
    var tag by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(text = stringResource(TLMR.strings.add_tag)) },
        text = {
            OutlinedTextField(
                value = tag,
                onValueChange = { tag = it },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
            )
        },
        confirmButton = {
            TextButton(
                enabled = tag.isNotBlank(),
                onClick = {
                    onAdd(tag.trim())
                    onDismissRequest()
                },
            ) {
                Text(text = stringResource(MR.strings.action_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(text = stringResource(MR.strings.action_cancel))
            }
        },
    )
}
