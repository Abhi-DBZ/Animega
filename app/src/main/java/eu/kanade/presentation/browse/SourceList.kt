package eu.kanade.presentation.browse

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.StringResource
import eu.kanade.presentation.components.TitleAndSubtitle
import eu.kanade.presentation.more.settings.widget.PreferenceCard
import eu.kanade.presentation.more.settings.widget.groupedRowShape
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.ScrollbarLazyColumn
import tachiyomi.presentation.core.components.TextButton
import tachiyomi.presentation.core.components.material.topSmallPaddingValues
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.screens.EmptyScreenAction
import tachiyomi.presentation.core.theme.accent
import tachiyomi.presentation.core.util.plus

/**
 * An anime or manga source, reduced to what the list draws.
 *
 * @property language the name of the source's language.
 * @property onClickLatest null if the source has no list of the latest titles.
 */
internal class SourceEntry(
    val key: String,
    val name: String,
    val language: String,
    val isPinned: Boolean,
    val icon: @Composable (Modifier) -> Unit,
    val onClick: () -> Unit,
    val onLongClick: () -> Unit,
    val onClickLatest: (() -> Unit)?,
    val onClickPin: () -> Unit,
)

/** Where the cards below the sources lead to. */
class SourceListLinks(
    val extensionUpdates: Int,
    val onClickDownloads: () -> Unit,
    val onClickExtensions: () -> Unit,
    val onClickChooseSources: () -> Unit,
    val onClickMigrate: () -> Unit,
)

/** The pinned sources as cards, all others as rows, and what else there is to do with sources below them. */
@Composable
internal fun SourceList(
    sources: List<SourceEntry>,
    links: SourceListLinks,
    contentPadding: PaddingValues,
) {
    if (sources.isEmpty()) {
        NoSourcesScreen(links = links, modifier = Modifier.padding(contentPadding))
        return
    }
    val (pinned, others) = sources.partition { it.isPinned }
    ScrollbarLazyColumn(contentPadding = contentPadding + topSmallPaddingValues) {
        if (pinned.isNotEmpty()) {
            sectionTitle(MR.strings.pinned_sources)
            items(
                items = pinned.chunked(PINNED_COLUMNS),
                key = { row -> "pinned-${row.first().key}" },
                contentType = { "pinned" },
            ) { row ->
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    row.forEach { PinnedSourceCard(source = it, modifier = Modifier.weight(1f)) }
                    repeat(PINNED_COLUMNS - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                }
            }
        }
        if (others.isNotEmpty()) {
            sectionTitle(TLMR.strings.browse_all_sources)
            itemsIndexed(
                items = others,
                key = { _, source -> "source-${source.key}" },
                contentType = { _, _ -> "source" },
            ) { index, source ->
                PreferenceCard(
                    shape = groupedRowShape(isFirst = index == 0, isLast = index == others.lastIndex),
                    modifier = Modifier.animateItem(),
                ) {
                    SourceRow(source)
                }
            }
        }
        sectionTitle(TLMR.strings.browse_manage)
        manageCards(links)
    }
}

@Composable
private fun NoSourcesScreen(links: SourceListLinks, modifier: Modifier = Modifier) {
    EmptyScreen(
        stringRes = TLMR.strings.empty_sources_message,
        modifier = modifier,
        actions = listOf(
            EmptyScreenAction(
                stringRes = MR.strings.label_extensions,
                icon = Icons.Outlined.Extension,
                onClick = links.onClickExtensions,
            ),
            // All of them could be switched off
            EmptyScreenAction(
                stringRes = TLMR.strings.browse_choose_sources,
                icon = Icons.Outlined.Checklist,
                onClick = links.onClickChooseSources,
            ),
            // Titles of a removed source can still move to another one
            EmptyScreenAction(
                stringRes = MR.strings.label_migration,
                icon = Icons.Outlined.SwapHoriz,
                onClick = links.onClickMigrate,
            ),
            // They stay reachable without any source installed
            EmptyScreenAction(
                stringRes = TLMR.strings.downloads_library_title,
                icon = Icons.Outlined.Download,
                onClick = links.onClickDownloads,
            ),
        ),
        icon = Icons.Outlined.Extension,
        heading = MR.strings.source_empty_screen,
    )
}

private fun LazyListScope.sectionTitle(titleRes: StringResource) {
    item(key = "title-${titleRes.resourceId}", contentType = "title") {
        Text(
            text = stringResource(titleRes),
            modifier = Modifier.padding(start = 20.dp, top = 16.dp, end = 20.dp, bottom = 8.dp),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun PinnedSourceCard(source: SourceEntry, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier
                .combinedClickable(onLongClick = source.onLongClick, onClick = source.onClick)
                .padding(start = 14.dp, top = 6.dp, end = 4.dp, bottom = 12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                source.icon(Modifier.size(36.dp))
                Spacer(modifier = Modifier.weight(1f))
                PinButton(source)
            }
            Text(
                text = source.name,
                modifier = Modifier.padding(top = 4.dp, end = 10.dp),
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SourceRow(source: SourceEntry) {
    Row(
        modifier = Modifier
            .combinedClickable(onLongClick = source.onLongClick, onClick = source.onClick)
            .padding(start = 12.dp, top = 6.dp, end = 4.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        source.icon(Modifier.size(40.dp))
        TitleAndSubtitle(title = source.name, subtitle = source.language, modifier = Modifier.weight(1f))
        if (source.onClickLatest != null) {
            TextButton(onClick = source.onClickLatest) {
                Text(text = stringResource(MR.strings.latest))
            }
        }
        PinButton(source)
    }
}

@Composable
private fun PinButton(source: SourceEntry) {
    IconButton(onClick = source.onClickPin) {
        Icon(
            imageVector = if (source.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
            contentDescription = stringResource(
                if (source.isPinned) MR.strings.action_unpin else MR.strings.action_pin,
            ),
            modifier = Modifier.size(20.dp),
            tint = if (source.isPinned) {
                MaterialTheme.colorScheme.accent
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}

private fun LazyListScope.manageCards(links: SourceListLinks) {
    item(key = "manage", contentType = "manage") {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ManageRow { cardModifier ->
                ManageCard(
                    icon = Icons.Outlined.Extension,
                    label = stringResource(MR.strings.label_extensions),
                    onClick = links.onClickExtensions,
                    modifier = cardModifier,
                    badgeCount = links.extensionUpdates,
                )
                ManageCard(
                    icon = Icons.Outlined.Checklist,
                    label = stringResource(TLMR.strings.browse_choose_sources),
                    onClick = links.onClickChooseSources,
                    modifier = cardModifier,
                )
            }
            ManageRow { cardModifier ->
                ManageCard(
                    icon = Icons.Outlined.SwapHoriz,
                    label = stringResource(MR.strings.label_migration),
                    onClick = links.onClickMigrate,
                    modifier = cardModifier,
                )
                ManageCard(
                    icon = Icons.Outlined.Download,
                    label = stringResource(TLMR.strings.downloads_library_title),
                    onClick = links.onClickDownloads,
                    modifier = cardModifier,
                )
            }
        }
    }
}

/** Two cards of the same size. */
@Composable
private fun ManageRow(cards: @Composable RowScope.(cardModifier: Modifier) -> Unit) {
    Row(
        modifier = Modifier.height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        cards(
            Modifier
                .weight(1f)
                .fillMaxHeight(),
        )
    }
}

/** A round icon with its name next to it. [badgeCount] sits on the icon's corner. */
@Composable
private fun ManageCard(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeCount: Int = 0,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BadgedBox(
                badge = {
                    if (badgeCount > 0) {
                        Badge(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ) {
                            Text(text = badgeCount.toString())
                        }
                    }
                },
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private const val PINNED_COLUMNS = 2
