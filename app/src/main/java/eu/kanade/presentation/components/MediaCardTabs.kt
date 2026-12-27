package eu.kanade.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.SmartDisplay
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** The icons of the two media, as the cards of [MediaCardTabs] show them. */
internal object MediaIcons {
    val Anime = Icons.Outlined.SmartDisplay
    val Manga = Icons.AutoMirrored.Outlined.MenuBook
}

/** @property summary says in a few words what is behind the card, like how many titles. */
internal data class MediaCard(val icon: ImageVector, val label: String, val summary: String)

/** Two cards to switch a page between anime and manga; the selected one is filled with the primary colour. */
@Composable
internal fun MediaCardTabs(
    cards: List<MediaCard>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        cards.forEachIndexed { index, card ->
            MediaCardTab(
                card = card,
                selected = index == selectedIndex,
                enabled = enabled,
                onClick = { onSelect(index) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun MediaCardTab(
    card: MediaCard,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val background by animateColorAsState(if (selected) colors.primary else colors.surfaceContainer)
    val title by animateColorAsState(if (selected) colors.onPrimary else colors.onSurface)
    val summary by animateColorAsState(
        if (selected) colors.onPrimary.copy(alpha = 0.75f) else colors.onSurfaceVariant,
    )
    val circle by animateColorAsState(if (selected) colors.onPrimary else colors.secondaryContainer)
    val icon by animateColorAsState(if (selected) colors.primary else colors.onSecondaryContainer)

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(background)
            .selectable(selected = selected, enabled = enabled, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(circle, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(imageVector = card.icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = icon)
        }
        Column {
            Text(
                text = card.label,
                color = title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = card.summary,
                color = summary,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
