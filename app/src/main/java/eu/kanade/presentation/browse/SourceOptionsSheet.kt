package eu.kanade.presentation.browse

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import eu.kanade.presentation.components.AdaptiveSheet
import eu.kanade.presentation.components.SheetAction
import eu.kanade.presentation.components.SheetItemHeader
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

/**
 * What can be done with a source.
 *
 * @param onClickDisable null for a source that is always there.
 */
@Composable
internal fun SourceOptionsSheet(
    name: String,
    language: String,
    isPinned: Boolean,
    onClickPin: () -> Unit,
    onClickDisable: (() -> Unit)?,
    onDismiss: () -> Unit,
    icon: @Composable () -> Unit,
) {
    AdaptiveSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.padding(vertical = MaterialTheme.padding.small)) {
            SheetItemHeader(title = name, subtitle = language, picture = icon)
            SheetAction(
                icon = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                label = stringResource(if (isPinned) MR.strings.action_unpin else MR.strings.action_pin),
                onClick = onClickPin,
            )
            if (onClickDisable != null) {
                SheetAction(
                    icon = Icons.Outlined.Block,
                    label = stringResource(MR.strings.action_disable),
                    onClick = onClickDisable,
                )
            }
        }
    }
}
