package eu.kanade.presentation.entries.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.ZeroCornerSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Input
import androidx.compose.material.icons.automirrored.outlined.LabelOff
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Cast
import androidx.compose.material.icons.outlined.EditCalendar
import androidx.compose.material.icons.outlined.NewLabel
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.StringResource
import eu.kanade.presentation.components.EntryDownloadDropdownMenu
import eu.kanade.presentation.components.MenuItem
import eu.kanade.presentation.components.RowSheet
import eu.kanade.presentation.components.SheetMenuGroup
import eu.kanade.presentation.entries.DownloadAction
import eu.kanade.tachiyomi.R
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import mihon.app.di.appGraph
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.automirroredrounded.Label
import mihon.icons.materialsymbols.rounded.BookmarkAdd
import mihon.icons.materialsymbols.rounded.BookmarkRemove
import mihon.icons.materialsymbols.rounded.Delete
import mihon.icons.materialsymbols.rounded.DoneAll
import mihon.icons.materialsymbols.rounded.Download
import mihon.icons.materialsymbols.rounded.MoreVert
import mihon.icons.materialsymbols.rounded.RemoveDone
import mihon.icons.materialsymbols.rounded.SwapCalls
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.PopupMenu
import tachiyomi.presentation.core.i18n.stringResource
import kotlin.time.Duration.Companion.seconds

@Composable
fun EntryBottomActionMenu(
    visible: Boolean,
    isManga: Boolean,
    modifier: Modifier = Modifier,
    onBookmarkClicked: (() -> Unit)? = null,
    onRemoveBookmarkClicked: (() -> Unit)? = null,
    onFillermarkClicked: (() -> Unit)? = null,
    onRemoveFillermarkClicked: (() -> Unit)? = null,
    onMarkAsViewedClicked: (() -> Unit)? = null,
    onMarkAsUnviewedClicked: (() -> Unit)? = null,
    onMarkPreviousAsViewedClicked: (() -> Unit)? = null,
    onDownloadClicked: (() -> Unit)? = null,
    onDeleteClicked: (() -> Unit)? = null,
    onExternalClicked: (() -> Unit)? = null,
    onInternalClicked: (() -> Unit)? = null,
    onSetDateClicked: (() -> Unit)? = null,
    onCastClicked: (() -> Unit)? = null,
) {
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(expandFrom = Alignment.Bottom),
        exit = shrinkVertically(shrinkTowards = Alignment.Bottom),
    ) {
        val context = LocalContext.current
        val playerPreferences = remember(context) { context.appGraph.playerPreferences }
        val usesExternalPlayer = playerPreferences.alwaysUseExternalPlayer().get()
        // The ones used most come first, as only those have a place in the bar
        val actions = listOfNotNull(
            onMarkAsViewedClicked?.let {
                BarAction(
                    shortLabel = if (isManga) MR.strings.label_read_chapters else AYMR.strings.label_watched_episodes,
                    label = if (isManga) MR.strings.action_mark_as_read else AYMR.strings.action_mark_as_seen,
                    icon = MaterialSymbols.Rounded.DoneAll,
                    onClick = it,
                )
            },
            onDownloadClicked?.let {
                BarAction(MR.strings.action_download, icon = MaterialSymbols.Rounded.Download, onClick = it)
            },
            onBookmarkClicked?.let {
                BarAction(
                    shortLabel = TLMR.strings.bar_bookmark,
                    label = if (isManga) MR.strings.action_bookmark else AYMR.strings.action_bookmark_episode,
                    icon = MaterialSymbols.Rounded.BookmarkAdd,
                    onClick = it,
                )
            },
            onDeleteClicked?.let {
                BarAction(MR.strings.action_delete, icon = MaterialSymbols.Rounded.Delete, onClick = it)
            },
            onCastClicked?.takeIf { !isManga }?.let {
                BarAction(
                    shortLabel = TLMR.strings.bar_cast,
                    label = TLMR.strings.action_cast,
                    icon = Icons.Outlined.Cast,
                    onClick = it,
                )
            },
            onMarkAsUnviewedClicked?.let {
                BarAction(
                    shortLabel = if (isManga) MR.strings.action_filter_unread else TLMR.strings.bar_unwatched,
                    label = if (isManga) MR.strings.action_mark_as_unread else AYMR.strings.action_mark_as_unseen,
                    icon = MaterialSymbols.Rounded.RemoveDone,
                    onClick = it,
                )
            },
            onRemoveBookmarkClicked?.let {
                BarAction(
                    shortLabel = TLMR.strings.bar_unbookmark,
                    label = if (isManga) {
                        MR.strings.action_remove_bookmark
                    } else {
                        AYMR.strings.action_remove_bookmark_episode
                    },
                    icon = MaterialSymbols.Rounded.BookmarkRemove,
                    onClick = it,
                )
            },
            onMarkPreviousAsViewedClicked?.let {
                BarAction(
                    label = if (isManga) {
                        MR.strings.action_mark_previous_as_read
                    } else {
                        AYMR.strings.action_mark_previous_as_seen
                    },
                    icon = ImageVector.vectorResource(R.drawable.ic_done_prev_24dp),
                    onClick = it,
                )
            },
            onFillermarkClicked?.let {
                BarAction(AYMR.strings.action_fillermark_episode, icon = Icons.Outlined.NewLabel, onClick = it)
            },
            onRemoveFillermarkClicked?.let {
                BarAction(
                    label = AYMR.strings.action_remove_fillermark_episode,
                    icon = Icons.AutoMirrored.Outlined.LabelOff,
                    onClick = it,
                )
            },
            onSetDateClicked?.let {
                BarAction(TLMR.strings.action_set_date, icon = Icons.Outlined.EditCalendar, onClick = it)
            },
            onExternalClicked?.takeIf { !isManga && !usesExternalPlayer }?.let {
                BarAction(
                    label = AYMR.strings.action_play_externally,
                    icon = Icons.AutoMirrored.Outlined.OpenInNew,
                    onClick = it,
                )
            },
            onInternalClicked?.takeIf { !isManga && usesExternalPlayer }?.let {
                BarAction(
                    label = AYMR.strings.action_play_internally,
                    icon = Icons.AutoMirrored.Outlined.Input,
                    onClick = it,
                )
            },
        )
        val barActions = if (actions.size > MAX_BAR_ACTIONS) actions.take(MAX_BAR_ACTIONS - 1) else actions
        val moreActions = actions.drop(barActions.size)
        var showsMore by remember { mutableStateOf(false) }
        Surface(
            modifier = modifier,
            shape = MaterialTheme.shapes.large.copy(
                bottomEnd = ZeroCornerSize,
                bottomStart = ZeroCornerSize,
            ),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Row(
                modifier = Modifier
                    .padding(
                        WindowInsets.navigationBars
                            .only(WindowInsetsSides.Bottom)
                            .asPaddingValues(),
                    )
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            ) {
                barActions.forEach { action ->
                    WordButton(
                        text = stringResource(action.shortLabel),
                        description = stringResource(action.label),
                        icon = action.icon,
                        onClick = action.onClick,
                    )
                }
                if (moreActions.isNotEmpty()) {
                    val more = stringResource(MR.strings.label_more)
                    WordButton(
                        text = more,
                        description = more,
                        icon = MaterialSymbols.Rounded.MoreVert,
                        onClick = { showsMore = true },
                    )
                }
            }
        }
        if (showsMore) {
            val onDismissRequest = { showsMore = false }
            RowSheet(title = stringResource(MR.strings.label_more), onDismissRequest = onDismissRequest) {
                SheetMenuGroup(
                    items = moreActions.map { MenuItem(stringResource(it.label), it.icon, it.onClick) },
                    onDismissRequest = onDismissRequest,
                )
            }
        }
    }
}

/** How many buttons with a word below them fit next to each other. */
private const val MAX_BAR_ACTIONS = 5

/** @property shortLabel for the bar, where there is room for one word. */
private class BarAction(
    val label: StringResource,
    val icon: ImageVector,
    val shortLabel: StringResource = label,
    val onClick: () -> Unit,
)

@Composable
private fun RowScope.WordButton(text: String, description: String, icon: ImageVector, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .weight(1f)
            .heightIn(min = 56.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClickLabel = description, role = Role.Button, onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(imageVector = icon, contentDescription = null)
        Text(
            text = text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelSmall,
        )
    }
}

@Composable
private fun RowScope.Button(
    title: String,
    icon: ImageVector,
    toConfirm: Boolean,
    onLongClick: () -> Unit,
    onClick: () -> Unit,
    content: (@Composable () -> Unit)? = null,
) {
    val animatedWeight by animateFloatAsState(
        targetValue = if (toConfirm) 2f else 1f,
        label = "weight",
    )
    Column(
        modifier = Modifier
            .size(48.dp)
            .weight(animatedWeight)
            .combinedClickable(
                interactionSource = null,
                indication = ripple(bounded = false),
                onLongClick = onLongClick,
                onClick = onClick,
            ),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
        )
        AnimatedVisibility(
            visible = toConfirm,
            enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
            exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut(),
        ) {
            Text(
                text = title,
                overflow = TextOverflow.Visible,
                maxLines = 1,
                style = MaterialTheme.typography.labelSmall,
            )
        }
        content?.invoke()
    }
}

@Composable
fun LibraryBottomActionMenu(
    visible: Boolean,
    onChangeCategoryClicked: () -> Unit,
    onMarkAsViewedClicked: () -> Unit,
    onMarkAsUnviewedClicked: () -> Unit,
    onDownloadClicked: ((DownloadAction) -> Unit)?,
    onDeleteClicked: () -> Unit,
    onMigrateClicked: (() -> Unit)? = null,
    // SY -->
    onClickResetInfo: (() -> Unit)?,
    // SY <--
    isManga: Boolean,
    modifier: Modifier = Modifier,
    onCastClicked: (() -> Unit)? = null,
) {
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(animationSpec = tween(delayMillis = 300)),
        exit = shrinkVertically(animationSpec = tween()),
    ) {
        val scope = rememberCoroutineScope()
        Surface(
            modifier = modifier,
            shape = MaterialTheme.shapes.large.copy(
                bottomEnd = ZeroCornerSize,
                bottomStart = ZeroCornerSize,
            ),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            val confirm = remember { mutableStateListOf(false, false, false, false, false, false, false) }
            var resetJob by remember { mutableStateOf<Job?>(null) }
            val onLongClickItem: (Int) -> Unit = { toConfirmIndex ->
                confirm.indices.forEach { i -> confirm[i] = i == toConfirmIndex }
                resetJob?.cancel()
                resetJob = scope.launch {
                    delay(1.seconds)
                    if (isActive) confirm[toConfirmIndex] = false
                }
            }
            val showOverflow = true
            var overflowExpanded by remember { mutableStateOf(false) }
            Row(
                modifier = Modifier
                    .windowInsetsPadding(
                        WindowInsets.navigationBars
                            .only(WindowInsetsSides.Bottom),
                    )
                    .padding(horizontal = 8.dp, vertical = 12.dp),
            ) {
                Button(
                    title = stringResource(MR.strings.action_move_category),
                    icon = MaterialSymbols.AutoMirroredRounded.Label,
                    toConfirm = confirm[0],
                    onLongClick = { onLongClickItem(0) },
                    onClick = onChangeCategoryClicked,
                )
                val viewed = if (isManga) MR.strings.action_mark_as_read else AYMR.strings.action_mark_as_seen
                Button(
                    title = stringResource(viewed),
                    icon = MaterialSymbols.Rounded.DoneAll,
                    toConfirm = confirm[1],
                    onLongClick = { onLongClickItem(1) },
                    onClick = onMarkAsViewedClicked,
                )
                val unviewed = if (isManga) MR.strings.action_mark_as_unread else AYMR.strings.action_mark_as_unseen
                Button(
                    title = stringResource(unviewed),
                    icon = MaterialSymbols.Rounded.RemoveDone,
                    toConfirm = confirm[2],
                    onLongClick = { onLongClickItem(2) },
                    onClick = onMarkAsUnviewedClicked,
                )
                if (onDownloadClicked != null) {
                    var downloadExpanded by remember { mutableStateOf(false) }
                    Button(
                        title = stringResource(MR.strings.action_download),
                        icon = MaterialSymbols.Rounded.Download,
                        toConfirm = confirm[3],
                        onLongClick = { onLongClickItem(3) },
                        onClick = { downloadExpanded = !downloadExpanded },
                    ) {
                        val onDismissRequest = { downloadExpanded = false }
                        EntryDownloadDropdownMenu(
                            expanded = downloadExpanded,
                            onDismissRequest = onDismissRequest,
                            onDownloadClicked = onDownloadClicked,
                            isManga = isManga,
                        )
                    }
                }
                if (onCastClicked != null) {
                    Button(
                        title = stringResource(TLMR.strings.action_cast),
                        icon = Icons.Outlined.Cast,
                        toConfirm = confirm[4],
                        onLongClick = { onLongClickItem(4) },
                        onClick = onCastClicked,
                    )
                }
                if (showOverflow) {
                    Button(
                        title = stringResource(MR.strings.label_more),
                        icon = MaterialSymbols.Rounded.MoreVert,
                        toConfirm = false,
                        onLongClick = {},
                        onClick = { overflowExpanded = !overflowExpanded },
                    ) {
                        PopupMenu(
                            expanded = overflowExpanded,
                            onDismissRequest = { overflowExpanded = false },
                        ) {
                            if (onMigrateClicked != null) {
                                DropdownMenuItem(
                                    text = { Text(text = stringResource(MR.strings.action_migrate)) },
                                    onClick = {
                                        onMigrateClicked()
                                        overflowExpanded = false
                                    },
                                )
                            }
                            DropdownMenuItem(
                                text = { Text(text = stringResource(MR.strings.action_delete)) },
                                onClick = {
                                    onDeleteClicked()
                                    overflowExpanded = false
                                },
                            )
                            // SY -->
                            if (onClickResetInfo != null) {
                                DropdownMenuItem(
                                    text = { Text(text = stringResource(TLMR.strings.reset_info)) },
                                    onClick = {
                                        onClickResetInfo()
                                        overflowExpanded = false
                                    },
                                )
                            }
                            // SY <--
                        }
                    }
                }
            }
        }
    }
}
