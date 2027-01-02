package eu.kanade.presentation.more.settings.screen.browse.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.RowSheet
import eu.kanade.presentation.components.RowText
import eu.kanade.presentation.components.SheetRow
import eu.kanade.presentation.more.settings.widget.PreferenceCard
import eu.kanade.presentation.more.settings.widget.groupedRowShape
import eu.kanade.tachiyomi.R
import mihon.domain.extension.model.ExtensionStore
import mihon.domain.extension.model.ExtensionStore.Companion.ANIMETAIL_SIGNATURE
import mihon.domain.extension.model.ExtensionStore.Companion.KEIYOUSHI_SIGNATURE
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.ContentCopy
import mihon.icons.materialsymbols.rounded.Delete
import mihon.icons.materialsymbols.rounded.MoreVert
import mihon.icons.materialsymbols.rounded.Public
import mihon.icons.materialsymbols.rounded.Visibility
import mihon.icons.materialsymbols.rounded.VisibilityOff
import mihon.icons.simpleicons.Discord
import mihon.icons.simpleicons.SimpleIcons
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.plus

@Composable
fun ExtensionStoresContent(
    repos: List<ExtensionStore>,
    lazyListState: LazyListState,
    paddingValues: PaddingValues,
    onCopy: (ExtensionStore) -> Unit,
    onOpenWebsite: (ExtensionStore) -> Unit,
    onOpenDiscord: (ExtensionStore) -> Unit,
    onClickDelete: (ExtensionStore) -> Unit,
    // KMK -->
    onClickEnable: (String) -> Unit,
    onClickDisable: (String) -> Unit,
    disabledRepos: Set<String>,
    // KMK <--
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        state = lazyListState,
        contentPadding = paddingValues + PaddingValues(bottom = 16.dp),
        modifier = modifier,
    ) {
        itemsIndexed(repos) { index, store ->
            ExtensionStoresListItem(
                modifier = Modifier.animateItem(),
                store = store,
                shape = groupedRowShape(isFirst = index == 0, isLast = index == repos.lastIndex),
                onOpenWebsite = { onOpenWebsite(store) },
                onOpenDiscord = { onOpenDiscord(store) },
                onCopy = { onCopy(store) },
                onDelete = { onClickDelete(store) },
                // KMK -->
                onEnable = { onClickEnable(store.indexUrl) },
                onDisable = { onClickDisable(store.indexUrl) },
                isDisabled = store.indexUrl in disabledRepos,
                // KMK <--
            )
        }
    }
}

@Composable
private fun ExtensionStoresListItem(
    store: ExtensionStore,
    shape: Shape,
    onOpenWebsite: () -> Unit,
    onOpenDiscord: () -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    // KMK -->
    isDisabled: Boolean,
    onEnable: () -> Unit,
    onDisable: () -> Unit,
    // KMK <--
) {
    var showActions by remember { mutableStateOf(false) }

    PreferenceCard(shape = shape, modifier = modifier) {
        Row(
            modifier = Modifier
                .clickable { showActions = true }
                .padding(start = 12.dp, top = 10.dp, end = 4.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                bitmap = ImageBitmap.imageResource(id = repoResId(store.signingKey)),
                contentDescription = null,
                alpha = if (isDisabled) 0.4f else 1f,
                modifier = Modifier
                    .size(44.dp)
                    .clip(MaterialTheme.shapes.medium),
            )
            RowText(
                title = store.name,
                subtitle = if (isDisabled) stringResource(MR.strings.disabled) else store.indexUrl,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 14.dp),
            )
            IconButton(onClick = { showActions = true }) {
                Icon(
                    imageVector = MaterialSymbols.Rounded.MoreVert,
                    contentDescription = stringResource(TLMR.strings.downloads_more_actions),
                )
            }
        }
    }

    if (showActions) {
        ExtensionStoreSheet(
            store = store,
            isDisabled = isDisabled,
            onOpenWebsite = onOpenWebsite,
            onOpenDiscord = onOpenDiscord,
            onCopy = onCopy,
            onToggleDisabled = if (isDisabled) onEnable else onDisable,
            onDelete = onDelete,
            onDismissRequest = { showActions = false },
        )
    }
}

@Composable
private fun ExtensionStoreSheet(
    store: ExtensionStore,
    isDisabled: Boolean,
    onOpenWebsite: () -> Unit,
    onOpenDiscord: () -> Unit,
    onCopy: () -> Unit,
    onToggleDisabled: () -> Unit,
    onDelete: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    val middle = groupedRowShape(isFirst = false, isLast = false)
    RowSheet(title = store.name, subtitle = store.indexUrl, onDismissRequest = onDismissRequest) {
        SheetRow(
            icon = MaterialSymbols.Rounded.Public,
            title = stringResource(MR.strings.action_open_in_browser),
            shape = groupedRowShape(isFirst = true, isLast = false),
            onClick = {
                onDismissRequest()
                onOpenWebsite()
            },
        )
        if (store.contact.discord != null) {
            SheetRow(
                icon = SimpleIcons.Discord,
                title = "Discord",
                shape = middle,
                onClick = {
                    onDismissRequest()
                    onOpenDiscord()
                },
            )
        }
        SheetRow(
            icon = MaterialSymbols.Rounded.ContentCopy,
            title = stringResource(MR.strings.action_copy_link),
            shape = middle,
            onClick = {
                onDismissRequest()
                onCopy()
            },
        )
        SheetRow(
            icon = if (isDisabled) MaterialSymbols.Rounded.Visibility else MaterialSymbols.Rounded.VisibilityOff,
            title = stringResource(if (isDisabled) TLMR.strings.action_enable else MR.strings.action_disable),
            shape = middle,
            onClick = {
                onDismissRequest()
                onToggleDisabled()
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

// KMK -->
fun repoResId(signingKey: String) = when (signingKey) {
    ANIMETAIL_SIGNATURE -> R.mipmap.animetail
    KEIYOUSHI_SIGNATURE -> R.mipmap.keiyoushi
    else -> R.mipmap.extension
}

@Preview
@Composable
fun ExtensionStoresContentPreview() {
    val contact = ExtensionStore.Contact("https://repo", null)
    val stores = listOf(
        ExtensionStore("https://repo", "Animetail", "", ANIMETAIL_SIGNATURE, contact, false),
        ExtensionStore("https://repo", "Keiyoushi", "", KEIYOUSHI_SIGNATURE, contact, false),
        ExtensionStore("https://repo", "Other", "", "key2", contact, false),
    )
    ExtensionStoresContent(
        repos = stores,
        lazyListState = LazyListState(),
        paddingValues = PaddingValues(),
        onCopy = {},
        onOpenWebsite = {},
        onOpenDiscord = {},
        onClickDelete = {},
        onClickEnable = {},
        onClickDisable = {},
        disabledRepos = setOf("https://repo"),
    )
}
// KMK <--
