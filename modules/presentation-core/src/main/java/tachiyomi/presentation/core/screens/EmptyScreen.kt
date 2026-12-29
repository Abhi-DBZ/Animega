package tachiyomi.presentation.core.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.StringResource
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.accent

data class EmptyScreenAction(
    val stringRes: StringResource,
    val icon: ImageVector,
    val onClick: () -> Unit,
)

@Composable
fun EmptyScreen(
    stringRes: StringResource,
    modifier: Modifier = Modifier,
    actions: List<EmptyScreenAction>? = null,
    icon: ImageVector = when (stringRes) {
        MR.strings.no_results_found -> Icons.Outlined.SearchOff
        else -> Icons.Outlined.Inbox
    },
    heading: StringResource? = null,
) {
    EmptyScreen(
        message = stringResource(stringRes),
        modifier = modifier,
        actions = actions,
        icon = icon,
        heading = heading,
    )
}

/**
 * Shown instead of a list that has nothing in it.
 *
 * @param actions what can be done about it, the most useful first.
 * @param heading says it in a few words, with [message] as the explanation below.
 */
@Composable
fun EmptyScreen(
    message: String,
    modifier: Modifier = Modifier,
    actions: List<EmptyScreenAction>? = null,
    icon: ImageVector = Icons.Outlined.Inbox,
    heading: StringResource? = null,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 32.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        EmptyScreenIcon(icon)
        if (heading != null) {
            Text(
                text = stringResource(heading),
                modifier = Modifier.padding(top = 20.dp),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
        }
        Text(
            text = message,
            modifier = Modifier.padding(top = if (heading != null) 8.dp else 20.dp),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (!actions.isNullOrEmpty()) {
            Column(
                modifier = Modifier
                    .padding(top = 24.dp)
                    .widthIn(max = 280.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                actions.forEachIndexed { index, action -> EmptyScreenButton(action = action, isMain = index == 0) }
            }
        }
    }
}

@Composable
private fun EmptyScreenIcon(icon: ImageVector) {
    Box(
        modifier = Modifier
            .size(128.dp)
            .background(MaterialTheme.colorScheme.surfaceContainer, CircleShape)
            .padding(17.dp)
            .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(48.dp),
            tint = MaterialTheme.colorScheme.accent,
        )
    }
}

@Composable
private fun EmptyScreenButton(action: EmptyScreenAction, isMain: Boolean) {
    val modifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 52.dp)
    val label = @Composable {
        Icon(imageVector = action.icon, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = stringResource(action.stringRes), textAlign = TextAlign.Center)
    }
    if (isMain) {
        Button(onClick = action.onClick, modifier = modifier) { label() }
    } else {
        FilledTonalButton(onClick = action.onClick, modifier = modifier) { label() }
    }
}
