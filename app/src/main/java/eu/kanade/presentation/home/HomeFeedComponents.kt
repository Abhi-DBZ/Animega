package eu.kanade.presentation.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Encabezado de sección reutilizable.
 */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        modifier = modifier.padding(horizontal = 16.dp, vertical = 12.dp),
    )
}

/**
 * Chips de filtro horizontal en el header para seleccionar el formato de contenido.
 */
@Composable
fun MediaFormatFilterChips(
    selectedMediaType: MediaType,
    onMediaTypeSelected: (MediaType) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(MediaType.entries.toTypedArray()) { mediaType ->
            val isSelected = selectedMediaType == mediaType
            val label = mediaType.getLabel()
            FilterChip(
                selected = isSelected,
                onClick = { onMediaTypeSelected(mediaType) },
                label = {
                    Text(
                        text = label,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = mediaType.icon,
                        contentDescription = label,
                        modifier = Modifier.size(18.dp),
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
                ),
                border = null,
                shape = RoundedCornerShape(if (isSelected) 20.dp else 12.dp),
            )
        }
    }
}

/**
 * Componente de sección reutilizable para el feed de inicio con soporte de filtrado y límite.
 */
@Composable
fun HomeFeedSection(
    title: String,
    items: List<HomeItemData>,
    selectedMediaType: MediaType,
    itemsPerSection: Int = 12,
    shouldFilterByType: Boolean = true,
    onItemClick: (HomeItemData) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return

    val filteredItems = remember(items, selectedMediaType, itemsPerSection, shouldFilterByType) {
        if (!shouldFilterByType || selectedMediaType == MediaType.ALL) {
            items
        } else {
            items.filter { it.mediaType == selectedMediaType }
        }.take(itemsPerSection)
    }

    if (filteredItems.isNotEmpty()) {
        Column(modifier = modifier) {
            SectionHeader(title = title)
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(filteredItems) { item ->
                    MediaPosterCard(
                        item = item,
                        onClick = { onItemClick(item) },
                    )
                }
            }
        }
    }
}
