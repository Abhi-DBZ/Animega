package eu.kanade.presentation.reader

import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.StringResource
import eu.kanade.domain.entries.manga.model.readerOrientation
import eu.kanade.presentation.components.RowSheet
import eu.kanade.presentation.components.SheetRow
import eu.kanade.presentation.more.settings.widget.groupedRowShape
import eu.kanade.tachiyomi.ui.reader.setting.ReaderOrientation
import eu.kanade.tachiyomi.ui.reader.setting.ReaderSettingsViewModel
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Check
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource

/** A tap on one of the orientations sets it for this manga. */
@Composable
fun OrientationSelectDialog(
    onDismissRequest: () -> Unit,
    viewModel: ReaderSettingsViewModel,
    onChange: (StringResource) -> Unit,
) {
    val manga by viewModel.mangaFlow.collectAsState()
    val orientation = remember(manga) { ReaderOrientation.fromPreference(manga?.readerOrientation?.toInt()) }

    RowSheet(title = stringResource(MR.strings.rotation_type), onDismissRequest = onDismissRequest) {
        ReaderOrientation.entries.forEachIndexed { index, mode ->
            SheetRow(
                title = stringResource(mode.stringRes),
                shape = groupedRowShape(isFirst = index == 0, isLast = index == ReaderOrientation.entries.lastIndex),
                onClick = {
                    if (mode != orientation) {
                        viewModel.setOrientation(mode)
                        onChange(mode.stringRes)
                    }
                    onDismissRequest()
                },
                icon = mode.icon,
                isSelected = mode == orientation,
                role = Role.RadioButton,
                minHeight = 46.dp,
                trailing = {
                    if (mode == orientation) {
                        Icon(imageVector = MaterialSymbols.Rounded.Check, contentDescription = null)
                    }
                },
            )
        }
    }
}
