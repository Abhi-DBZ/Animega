package mihon.feature.migration.list.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.PluralsResource
import eu.kanade.presentation.components.DropdownMenu
import eu.kanade.presentation.entries.components.ItemCover
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.automirroredrounded.ArrowForward
import mihon.icons.materialsymbols.rounded.Close
import mihon.icons.materialsymbols.rounded.MoreVert
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.Badge
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource

/**
 * A title in a source, either the one to move or the one found for it.
 *
 * @property cover the anime or manga.
 * @property latestItem the number of the last episode or chapter, or null if it isn't known.
 */
internal data class MigrationSide(
    val cover: Any,
    val title: String,
    val source: String,
    val itemCount: Int,
    val latestItem: String?,
    val onClick: () -> Unit,
)

internal sealed interface MigrationMatch {
    data object Searching : MigrationMatch
    data object NotFound : MigrationMatch
    data class Found(val side: MigrationSide) : MigrationMatch
}

/** @param itemCountText how to say how many episodes or chapters there are. */
@Composable
internal fun MigrationCard(
    from: MigrationSide,
    match: MigrationMatch,
    itemCountText: PluralsResource,
    onSearchManually: () -> Unit,
    onSkip: () -> Unit,
    onMigrate: () -> Unit,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .padding(horizontal = 16.dp, vertical = 5.dp)
            .fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(modifier = Modifier.padding(start = 14.dp, top = 4.dp, end = 4.dp, bottom = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = from.title,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                CardMenu(
                    match = match,
                    onSearchManually = onSearchManually,
                    onSkip = onSkip,
                    onMigrate = onMigrate,
                    onCopy = onCopy,
                )
            }
            Row(
                modifier = Modifier.padding(end = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SideInfo(side = from, itemCountText = itemCountText, modifier = Modifier.weight(1f))
                Icon(
                    imageVector = MaterialSymbols.AutoMirroredRounded.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    when (match) {
                        MigrationMatch.Searching -> CircularProgressIndicator(
                            modifier = Modifier.align(Alignment.Center),
                        )

                        MigrationMatch.NotFound -> NothingFound(onSearchManually)

                        is MigrationMatch.Found -> SideInfo(
                            side = match.side,
                            itemCountText = itemCountText,
                            title = match.side.title.takeIf { it != from.title },
                            moreItems = match.side.itemCount - from.itemCount,
                        )
                    }
                }
            }
        }
    }
}

/** @param title only given if it's another one than on the card. */
@Composable
private fun SideInfo(
    side: MigrationSide,
    itemCountText: PluralsResource,
    modifier: Modifier = Modifier,
    title: String? = null,
    moreItems: Int = 0,
) {
    Row(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = side.onClick),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ItemCover.Book(
            data = side.cover,
            modifier = Modifier.width(52.dp),
            shape = RoundedCornerShape(12.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = side.source,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (title != null) DetailText(text = title)
            DetailText(text = pluralStringResource(itemCountText, side.itemCount, side.itemCount))
            DetailText(
                text = stringResource(
                    MR.strings.migrationListScreen_latestChapterLabel,
                    side.latestItem ?: stringResource(MR.strings.migrationListScreen_unknownLatestChapter),
                ),
            )
            if (moreItems > 0) Badge(text = "+$moreItems", shape = CircleShape)
        }
    }
}

@Composable
private fun DetailText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun NothingFound(onSearchManually: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = stringResource(MR.strings.migrationListScreen_noMatchFoundText),
            style = MaterialTheme.typography.bodyMedium,
        )
        FilledTonalButton(onClick = onSearchManually) {
            Text(text = stringResource(MR.strings.action_search))
        }
    }
}

@Composable
private fun CardMenu(
    match: MigrationMatch,
    onSearchManually: () -> Unit,
    onSkip: () -> Unit,
    onMigrate: () -> Unit,
    onCopy: () -> Unit,
) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    if (match == MigrationMatch.Searching) {
        IconButton(onClick = onSkip) {
            Icon(
                imageVector = MaterialSymbols.Rounded.Close,
                contentDescription = stringResource(MR.strings.migrationListScreen_skipActionLabel),
            )
        }
        return
    }
    Box {
        IconButton(onClick = { isExpanded = true }) {
            Icon(
                imageVector = MaterialSymbols.Rounded.MoreVert,
                contentDescription = stringResource(MR.strings.label_more),
            )
        }
        DropdownMenu(expanded = isExpanded, onDismissRequest = { isExpanded = false }) {
            val actions = buildList {
                add(MR.strings.migrationListScreen_searchManuallyActionLabel to onSearchManually)
                add(MR.strings.migrationListScreen_skipActionLabel to onSkip)
                if (match is MigrationMatch.Found) {
                    add(MR.strings.migrationListScreen_migrateNowActionLabel to onMigrate)
                    add(MR.strings.migrationListScreen_copyNowActionLabel to onCopy)
                }
            }
            actions.forEach { (label, onClick) ->
                DropdownMenuItem(
                    text = { Text(text = stringResource(label)) },
                    onClick = {
                        isExpanded = false
                        onClick()
                    },
                )
            }
        }
    }
}

/** For all titles at once, as soon as every search is over. */
@Composable
internal fun MigrationButtons(enabled: Boolean, onCopy: () -> Unit, onMigrate: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
        Row(
            modifier = Modifier
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilledTonalButton(onClick = onCopy, modifier = Modifier.weight(1f), enabled = enabled) {
                Text(text = stringResource(MR.strings.migrationListScreen_copyActionLabel))
            }
            Button(onClick = onMigrate, modifier = Modifier.weight(1f), enabled = enabled) {
                Text(text = stringResource(MR.strings.migrationListScreen_migrateActionLabel))
            }
        }
    }
}
