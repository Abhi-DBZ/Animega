package eu.kanade.presentation.browse

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.StringResource
import eu.kanade.domain.source.interactor.SetMigrateSorting
import eu.kanade.presentation.components.TitleAndSubtitle
import eu.kanade.presentation.more.settings.widget.PreferenceCard
import eu.kanade.presentation.more.settings.widget.groupedRowShape
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.ScrollbarLazyColumn
import tachiyomi.presentation.core.components.material.PopupMenu
import tachiyomi.presentation.core.components.material.topSmallPaddingValues
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.accent
import tachiyomi.presentation.core.util.plus

/**
 * An anime or manga source with titles in the library, reduced to what the list draws.
 *
 * @property language the name of the source's language, empty if it has none.
 * @property isMissing whether its extension isn't installed.
 */
internal class MigrateSourceEntry(
    val id: Long,
    val name: String,
    val language: String,
    val isMissing: Boolean,
    val titleCount: Int,
    val icon: @Composable (Modifier) -> Unit,
    val onClick: () -> Unit,
    val onLongClick: () -> Unit,
)

/** The sources that titles can be moved away from. */
@Composable
internal fun MigrateSourceList(
    entries: List<MigrateSourceEntry>,
    sortingMode: SetMigrateSorting.Mode,
    sortingDirection: SetMigrateSorting.Direction,
    onSort: (SetMigrateSorting.Mode, SetMigrateSorting.Direction) -> Unit,
    contentPadding: PaddingValues,
) {
    ScrollbarLazyColumn(contentPadding = contentPadding + topSmallPaddingValues) {
        item(key = "header", contentType = "header") {
            Row(
                modifier = Modifier.padding(start = 20.dp, top = 4.dp, end = 16.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(TLMR.strings.migrate_from),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                SortButton(mode = sortingMode, direction = sortingDirection, onSort = onSort)
            }
        }
        itemsIndexed(
            items = entries,
            key = { _, entry -> "migrate-${entry.id}" },
            contentType = { _, _ -> "source" },
        ) { index, entry ->
            PreferenceCard(
                shape = groupedRowShape(isFirst = index == 0, isLast = index == entries.lastIndex),
                modifier = Modifier.animateItem(),
            ) {
                MigrateSourceRow(entry)
            }
        }
    }
}

@Composable
private fun MigrateSourceRow(entry: MigrateSourceEntry) {
    val missing = stringResource(MR.strings.not_installed)
    Row(
        modifier = Modifier
            .combinedClickable(onLongClick = entry.onLongClick, onClick = entry.onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        entry.icon(Modifier.size(40.dp))
        TitleAndSubtitle(
            title = entry.name,
            subtitle = listOfNotNull(
                entry.language.takeIf { it.isNotEmpty() },
                missing.takeIf { entry.isMissing },
            ).joinToString(" \u2022 "),
            modifier = Modifier.weight(1f),
        )
        Text(
            text = pluralStringResource(TLMR.plurals.downloads_title_count, entry.titleCount, entry.titleCount),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.accent,
        )
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            modifier = Modifier.padding(start = 8.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private enum class SourceSort(
    val mode: SetMigrateSorting.Mode,
    val direction: SetMigrateSorting.Direction,
    val labelRes: StringResource,
) {
    NameAscending(
        SetMigrateSorting.Mode.ALPHABETICAL,
        SetMigrateSorting.Direction.ASCENDING,
        TLMR.strings.migrate_sort_name_ascending,
    ),
    NameDescending(
        SetMigrateSorting.Mode.ALPHABETICAL,
        SetMigrateSorting.Direction.DESCENDING,
        TLMR.strings.migrate_sort_name_descending,
    ),
    TitlesDescending(
        SetMigrateSorting.Mode.TOTAL,
        SetMigrateSorting.Direction.DESCENDING,
        TLMR.strings.migrate_sort_titles_descending,
    ),
    TitlesAscending(
        SetMigrateSorting.Mode.TOTAL,
        SetMigrateSorting.Direction.ASCENDING,
        TLMR.strings.migrate_sort_titles_ascending,
    ),
}

/** Shows what the list is sorted by and opens a menu to change it. */
@Composable
private fun SortButton(
    mode: SetMigrateSorting.Mode,
    direction: SetMigrateSorting.Direction,
    onSort: (SetMigrateSorting.Mode, SetMigrateSorting.Direction) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val label = when (mode) {
        SetMigrateSorting.Mode.ALPHABETICAL -> TLMR.strings.migrate_sort_name
        SetMigrateSorting.Mode.TOTAL -> TLMR.strings.migrate_sort_titles
    }
    val arrow = when (direction) {
        SetMigrateSorting.Direction.ASCENDING -> Icons.Outlined.ArrowUpward
        SetMigrateSorting.Direction.DESCENDING -> Icons.Outlined.ArrowDownward
    }
    Box {
        FilledTonalButton(
            onClick = { expanded = true },
            contentPadding = PaddingValues(horizontal = 16.dp),
        ) {
            Text(text = stringResource(label))
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = arrow,
                contentDescription = stringResource(MR.strings.action_sort),
                modifier = Modifier.size(18.dp),
            )
        }
        PopupMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            SourceSort.entries.forEach { sort ->
                val selected = sort.mode == mode && sort.direction == direction
                DropdownMenuItem(
                    text = { Text(text = stringResource(sort.labelRes)) },
                    trailingIcon = if (selected) {
                        { Icon(imageVector = Icons.Outlined.Check, contentDescription = null) }
                    } else {
                        null
                    },
                    onClick = {
                        expanded = false
                        onSort(sort.mode, sort.direction)
                    },
                )
            }
        }
    }
}
