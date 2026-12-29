package eu.kanade.presentation.reader

import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.StringResource
import eu.kanade.domain.entries.manga.model.readingMode
import eu.kanade.presentation.components.RowSheet
import eu.kanade.presentation.components.SheetRow
import eu.kanade.presentation.more.settings.widget.groupedRowShape
import eu.kanade.tachiyomi.ui.reader.setting.ReaderSettingsViewModel
import eu.kanade.tachiyomi.ui.reader.setting.ReadingMode
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Check
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource

/** A tap on one of the modes sets it for this manga. */
@Composable
fun ReadingModeSelectDialog(
    onDismissRequest: () -> Unit,
    viewModel: ReaderSettingsViewModel,
    onChange: (StringResource) -> Unit,
) {
    val manga by viewModel.mangaFlow.collectAsState()
    val readingMode = remember(manga) { ReadingMode.fromPreference(manga?.readingMode?.toInt()) }

    RowSheet(title = stringResource(MR.strings.pref_category_reading_mode), onDismissRequest = onDismissRequest) {
        ReadingMode.entries.forEachIndexed { index, mode ->
            SheetRow(
                title = stringResource(mode.stringRes),
                shape = groupedRowShape(isFirst = index == 0, isLast = index == ReadingMode.entries.lastIndex),
                onClick = {
                    if (mode != readingMode) {
                        viewModel.setReadingMode(mode)
                        onChange(mode.stringRes)
                    }
                    onDismissRequest()
                },
                icon = ImageVector.vectorResource(mode.iconRes),
                isSelected = mode == readingMode,
                role = Role.RadioButton,
                minHeight = 46.dp,
                trailing = {
                    if (mode == readingMode) {
                        Icon(imageVector = MaterialSymbols.Rounded.Check, contentDescription = null)
                    }
                },
            )
        }
    }
}
