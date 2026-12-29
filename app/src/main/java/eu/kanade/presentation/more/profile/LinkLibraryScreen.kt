package eu.kanade.presentation.more.profile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.StringResource
import eu.kanade.domain.history.HistoryMedia
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.entries.components.ItemCover
import eu.kanade.tachiyomi.data.anilist.AniListTitle
import eu.kanade.tachiyomi.data.anilist.LibraryLinker
import eu.kanade.tachiyomi.data.anilist.LibraryLinker.State
import mihon.app.di.appGraph
import mihon.core.navigation.AnimeRoute
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.MangaRoute
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.TextButton
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.accent

/** Finds the whole library on AniList and links what the user agrees with. */
@Composable
fun LinkLibraryScreen() {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val linker = remember { context.appGraph.libraryLinker }
    val state by linker.state.collectAsState()
    val account by rememberAniListAccount()
    var isConfirming by rememberSaveable { mutableStateOf(false) }
    val ready = state as? State.Ready
    val selectedCount = ready?.entries.orEmpty().count { it.isSelected }

    Scaffold(
        topBar = { scrollBehavior ->
            AppBar(
                title = stringResource(TLMR.strings.link_library),
                navigateUp = navigator::pop,
                scrollBehavior = scrollBehavior,
            )
        },
        bottomBar = {
            if (ready != null && ready.entries.isNotEmpty()) {
                Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
                    Button(
                        onClick = { isConfirming = true },
                        modifier = Modifier
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .fillMaxWidth()
                            .height(52.dp),
                        enabled = selectedCount > 0,
                    ) {
                        Text(text = stringResource(TLMR.strings.link_library_link, selectedCount))
                    }
                }
            }
        },
    ) { contentPadding ->
        when (val current = state) {
            State.Idle -> Message(
                text = stringResource(
                    if (account != null) TLMR.strings.link_library_intro else TLMR.strings.link_library_login,
                ),
                contentPadding = contentPadding,
                action = if (account != null) TLMR.strings.link_library_find else null,
                onAction = linker::findMatches,
            )

            is State.Searching -> Progress(
                text = stringResource(TLMR.strings.link_library_searching, current.done, current.total),
                done = current.done,
                total = current.total,
                contentPadding = contentPadding,
                onCancel = linker::cancelSearch,
            )

            is State.Ready -> if (current.entries.isEmpty()) {
                Message(
                    text = stringResource(TLMR.strings.link_library_nothing),
                    contentPadding = contentPadding,
                )
            } else {
                Matches(
                    entries = current.entries,
                    contentPadding = contentPadding,
                    onToggle = linker::toggle,
                    onOpen = { title ->
                        navigator.push(
                            when (title.media) {
                                HistoryMedia.Anime -> AnimeRoute(title.id)
                                HistoryMedia.Manga -> MangaRoute(title.id)
                            },
                        )
                    },
                )
            }

            is State.Linking -> Progress(
                text = stringResource(TLMR.strings.link_library_linking, current.done, current.total),
                done = current.done,
                total = current.total,
                contentPadding = contentPadding,
            )

            is State.Done -> Message(
                text = buildString {
                    append(stringResource(TLMR.strings.link_library_done, current.linked))
                    if (current.failed.isNotEmpty()) {
                        append("\n\n")
                        append(stringResource(TLMR.strings.link_library_failed))
                        current.failed.forEach { append("\n").append(it.title) }
                    }
                },
                contentPadding = contentPadding,
                action = MR.strings.action_ok,
                onAction = {
                    linker.reset()
                    navigator.pop()
                },
            )

            State.Failed -> Message(
                text = stringResource(TLMR.strings.link_library_error),
                contentPadding = contentPadding,
                action = MR.strings.action_retry,
                onAction = linker::findMatches,
            )
        }
    }

    if (isConfirming) {
        AlertDialog(
            onDismissRequest = { isConfirming = false },
            title = { Text(text = stringResource(TLMR.strings.link_library_confirm_title, account?.name.orEmpty())) },
            text = { Text(text = stringResource(TLMR.strings.link_library_confirm, selectedCount)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        isConfirming = false
                        linker.linkSelected()
                    },
                ) {
                    Text(text = stringResource(TLMR.strings.link_library_link, selectedCount))
                }
            },
            dismissButton = {
                TextButton(onClick = { isConfirming = false }) {
                    Text(text = stringResource(MR.strings.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun Matches(
    entries: List<LibraryLinker.Entry>,
    contentPadding: PaddingValues,
    onToggle: (LibraryLinker.Entry) -> Unit,
    onOpen: (LibraryLinker.Title) -> Unit,
) {
    val (found, missing) = remember(entries) { entries.partition { it.match != null } }
    val (clear, unclear) = remember(found) { found.partition { it.isClear } }
    LazyColumn(contentPadding = contentPadding) {
        section(
            titleRes = TLMR.strings.link_library_check,
            infoRes = TLMR.strings.link_library_check_info,
            entries = unclear,
            onClick = onToggle,
        )
        section(
            titleRes = TLMR.strings.link_library_clear,
            infoRes = TLMR.strings.link_library_clear_info,
            entries = clear,
            onClick = onToggle,
        )
        section(
            titleRes = TLMR.strings.link_library_missing,
            infoRes = TLMR.strings.link_library_missing_info,
            entries = missing,
            onClick = { onOpen(it.title) },
        )
    }
}

private fun LazyListScope.section(
    titleRes: StringResource,
    infoRes: StringResource,
    entries: List<LibraryLinker.Entry>,
    onClick: (LibraryLinker.Entry) -> Unit,
) {
    if (entries.isEmpty()) return
    item(key = titleRes.resourceId) {
        Column(modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 8.dp)) {
            Text(
                text = "${stringResource(titleRes)} (${entries.size})",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.accent,
            )
            Text(
                text = stringResource(infoRes),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    items(items = entries, key = { "${it.title.media}_${it.title.id}" }) { entry ->
        MatchRow(entry = entry, onClick = { onClick(entry) })
    }
}

/** The title in the library, and below it what it would be linked with. */
@Composable
private fun MatchRow(entry: LibraryLinker.Entry, onClick: () -> Unit) {
    val match = entry.match
    val action = if (match != null) {
        Modifier.toggleable(value = entry.isSelected, role = Role.Checkbox, onValueChange = { onClick() })
    } else {
        Modifier.clickable(onClick = onClick)
    }
    Row(
        modifier = action
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ItemCover.Book(data = entry.title.cover, modifier = Modifier.width(44.dp))
        if (match != null) ItemCover.Book(data = match.coverUrl, modifier = Modifier.width(44.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.title.title,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (match != null) {
                Text(
                    text = "→ ${match.description()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (match != null) Checkbox(checked = entry.isSelected, onCheckedChange = null)
    }
}

/** "One Piece • TV • 1999" */
private fun AniListTitle.description(): String {
    return listOfNotNull(title, format?.replace('_', ' '), year?.toString()).joinToString(" • ")
}

@Composable
private fun Message(
    text: String,
    contentPadding: PaddingValues,
    action: StringResource? = null,
    onAction: () -> Unit = {},
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            Text(
                text = text,
                modifier = Modifier.padding(horizontal = 32.dp, vertical = 16.dp),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
            )
        }
        if (action != null) {
            item {
                Button(onClick = onAction) { Text(text = stringResource(action)) }
            }
        }
    }
}

@Composable
private fun Progress(
    text: String,
    done: Int,
    total: Int,
    contentPadding: PaddingValues,
    onCancel: (() -> Unit)? = null,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .padding(horizontal = 32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = text, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(16.dp))
        if (total == 0) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        } else {
            LinearProgressIndicator(progress = { done.toFloat() / total }, modifier = Modifier.fillMaxWidth())
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(TLMR.strings.link_library_background),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (onCancel != null) {
            TextButton(onClick = onCancel) { Text(text = stringResource(MR.strings.action_cancel)) }
        }
    }
}
