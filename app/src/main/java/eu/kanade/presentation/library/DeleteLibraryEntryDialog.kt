package eu.kanade.presentation.library

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.icerock.moko.resources.StringResource
import eu.kanade.presentation.components.ConfirmDialog
import tachiyomi.core.common.preference.CheckboxState
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.LabeledCheckbox
import tachiyomi.presentation.core.i18n.stringResource

/** @param title the title to remove, or null if there is more than one. */
@Composable
fun DeleteLibraryEntryDialog(
    title: String?,
    containsLocalEntry: Boolean,
    onDismissRequest: () -> Unit,
    onConfirm: (Boolean, Boolean) -> Unit,
    isManga: Boolean,
) {
    var list by remember {
        mutableStateOf(
            buildList<CheckboxState.State<StringResource>> {
                val checkbox1 = if (isManga) AYMR.strings.manga_from_library else AYMR.strings.anime_from_library
                add(CheckboxState.State.None(checkbox1))
                if (!containsLocalEntry) {
                    val checkbox2 = if (isManga) MR.strings.downloaded_chapters else AYMR.strings.downloaded_episodes
                    add(CheckboxState.State.None(checkbox2))
                }
            },
        )
    }
    ConfirmDialog(
        title = if (title != null) {
            stringResource(TLMR.strings.remove_entry_title, title)
        } else {
            stringResource(MR.strings.action_remove)
        },
        onDismissRequest = onDismissRequest,
        onConfirm = {
            onDismissRequest()
            onConfirm(
                list[0].isChecked,
                list.getOrElse(1) { CheckboxState.State.None(0) }.isChecked,
            )
        },
        confirmLabel = stringResource(MR.strings.action_remove),
        confirmEnabled = list.any { it.isChecked },
    ) {
        list.forEach { state ->
            LabeledCheckbox(
                label = stringResource(state.value),
                checked = state.isChecked,
                onCheckedChange = {
                    val index = list.indexOf(state)
                    if (index != -1) {
                        val mutableList = list.toMutableList()
                        mutableList[index] = state.next() as CheckboxState.State<StringResource>
                        list = mutableList.toList()
                    }
                },
            )
        }
    }
}
