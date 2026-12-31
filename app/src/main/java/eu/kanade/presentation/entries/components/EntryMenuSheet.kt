package eu.kanade.presentation.entries.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.MenuItem
import eu.kanade.presentation.components.RowSheet
import eu.kanade.presentation.components.SheetMenuGroup
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/** What can be done with a title besides what has a button of its own. Null leaves something out. */
@Composable
internal fun EntryMenuSheet(
    title: String,
    onDismissRequest: () -> Unit,
    onClickShare: (() -> Unit)?,
    onClickRefresh: () -> Unit,
    onClickEditInfo: (() -> Unit)?,
    onClickEditCategory: (() -> Unit)?,
    onClickMigrate: (() -> Unit)?,
    onClickEditNotes: () -> Unit,
    onClickSuggestions: (() -> Unit)?,
    onClickAudioLanguage: (() -> Unit)?,
    onClickIntroLength: (() -> Unit)?,
    onClickDetectOpenings: (() -> Unit)?,
    onClickAutoDownload: (() -> Unit)?,
    onClickServerOrder: (() -> Unit)?,
    onClickSourceSettings: (() -> Unit)?,
) {
    RowSheet(title = title, onDismissRequest = onDismissRequest) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOfNotNull(
                onClickShare?.let { MenuItem(stringResource(MR.strings.action_share), Icons.Outlined.Share, it) },
                MenuItem(stringResource(MR.strings.action_webview_refresh), Icons.Outlined.Refresh, onClickRefresh),
                onClickEditInfo?.let {
                    MenuItem(stringResource(TLMR.strings.action_edit_info), Icons.Outlined.Edit, it)
                },
                onClickEditCategory?.let {
                    MenuItem(stringResource(MR.strings.categories), Icons.AutoMirrored.Outlined.Label, it)
                },
            ).forEach { MenuTile(item = it, onDismissRequest = onDismissRequest) }
        }
        SheetMenuGroup(
            title = stringResource(TLMR.strings.entry_menu_title),
            items = listOfNotNull(
                onClickMigrate?.let {
                    MenuItem(stringResource(TLMR.strings.entry_menu_move_source), Icons.Outlined.SwapHoriz, it)
                },
                MenuItem(stringResource(MR.strings.action_notes), Icons.Outlined.EditNote, onClickEditNotes),
                onClickSuggestions?.let {
                    MenuItem(
                        label = stringResource(TLMR.strings.pref_source_related_mangas),
                        icon = Icons.Outlined.AutoAwesome,
                        onClick = it,
                    )
                },
            ),
            onDismissRequest = onDismissRequest,
        )
        SheetMenuGroup(
            title = stringResource(TLMR.strings.entry_menu_watching),
            items = listOfNotNull(
                onClickAudioLanguage?.let {
                    MenuItem(stringResource(TLMR.strings.action_audio_language), Icons.Outlined.Language, it)
                },
                onClickIntroLength?.let {
                    MenuItem(stringResource(AYMR.strings.action_change_intro_length), Icons.Outlined.Timer, it)
                },
                onClickDetectOpenings?.let {
                    MenuItem(stringResource(TLMR.strings.action_detect_op_ed), Icons.Outlined.Search, it)
                },
                onClickAutoDownload?.let {
                    MenuItem(
                        label = stringResource(TLMR.strings.action_auto_download_new_episodes),
                        icon = Icons.Outlined.Download,
                        onClick = it,
                    )
                },
            ),
            onDismissRequest = onDismissRequest,
        )
        SheetMenuGroup(
            title = stringResource(TLMR.strings.entry_menu_source),
            items = listOfNotNull(
                onClickServerOrder?.let {
                    MenuItem(stringResource(TLMR.strings.entry_menu_server_order), Icons.Outlined.SwapVert, it)
                },
                onClickSourceSettings?.let {
                    MenuItem(stringResource(TLMR.strings.entry_menu_source_settings), Icons.Outlined.Settings, it)
                },
            ),
            onDismissRequest = onDismissRequest,
        )
    }
}

@Composable
private fun RowScope.MenuTile(item: MenuItem, onDismissRequest: () -> Unit) {
    Surface(
        modifier = Modifier.weight(1f),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
    ) {
        Column(
            modifier = Modifier
                .clickable(role = Role.Button) {
                    onDismissRequest()
                    item.onClick()
                }
                .heightIn(min = 76.dp)
                .padding(horizontal = 6.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(imageVector = item.icon, contentDescription = null)
            Text(
                text = item.label,
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
