package eu.kanade.presentation.browse.components

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.AdaptiveSheet
import eu.kanade.presentation.library.components.LibraryChips
import eu.kanade.tachiyomi.util.system.LocaleHelper
import mihon.presentation.core.util.isTabletUi
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.accent

/** Narrows the list of extensions down to some stores, and picks the languages it has. */
@Composable
internal fun ExtensionFilterSheet(
    filters: ExtensionFilters,
    onToggleStore: (String) -> Unit,
    onToggleLanguage: (String) -> Unit,
    onReset: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    val context = LocalContext.current
    val isLowScreen = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE && !isTabletUi()
    // The ones that are on come first, but a language shouldn't jump away when it's tapped
    val languages = remember(filters.languages.toSet()) { filters.languages }

    AdaptiveSheet(onDismissRequest = onDismissRequest) {
        Column(modifier = Modifier.fillMaxHeight(if (isLowScreen) 0.95f else 0.65f)) {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp)
                    .size(width = 32.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.outlineVariant)
                    .align(Alignment.CenterHorizontally),
            )
            Row(
                modifier = Modifier
                    .height(56.dp)
                    .padding(start = 24.dp, end = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(MR.strings.action_filter),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                if (filters.activeCount > 0) {
                    FilledTonalButton(onClick = onReset) {
                        Text(text = stringResource(MR.strings.action_reset))
                    }
                }
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 16.dp),
            ) {
                // Nothing to choose from with a single one
                if (filters.stores.size > 1) {
                    SectionTitle(text = stringResource(MR.strings.extensionStores))
                    LibraryChips {
                        filters.stores.forEach { store ->
                            FilterOption(
                                label = store.name,
                                isSelected = store.indexUrl in filters.selectedStores,
                                onClick = { onToggleStore(store.indexUrl) },
                            )
                        }
                    }
                }
                SectionTitle(text = stringResource(TLMR.strings.extensions_filter_languages))
                LibraryChips {
                    languages.forEach { language ->
                        val name = LocaleHelper.getSourceDisplayName(language, context)
                        val count = filters.languageCounts[language]
                        FilterOption(
                            label = if (count == null) name else "$name · $count",
                            isSelected = language in filters.enabledLanguages,
                            onClick = { onToggleLanguage(language) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 4.dp),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun FilterOption(label: String, isSelected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = isSelected,
        onClick = onClick,
        label = { Text(text = label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = if (isSelected) {
            { Icon(imageVector = Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
        } else {
            null
        },
        shape = CircleShape,
    )
}

/**
 * Tells that there are more extensions in languages that are turned off. A single language is turned on right away.
 *
 * @param hiddenLanguages how many there are in each of them.
 */
@Composable
internal fun HiddenLanguagesRow(
    hiddenLanguages: Map<String, Int>,
    onShowLanguage: (String) -> Unit,
    onOpenFilter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val onlyLanguage = hiddenLanguages.keys.singleOrNull()
    val count = hiddenLanguages.values.sum()
    Surface(
        onClick = { if (onlyLanguage != null) onShowLanguage(onlyLanguage) else onOpenFilter() },
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 56.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.Language,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = if (onlyLanguage != null) {
                    stringResource(
                        TLMR.strings.extensions_more_in_language,
                        count,
                        LocaleHelper.getSourceDisplayName(onlyLanguage, context),
                    )
                } else {
                    stringResource(TLMR.strings.extensions_more_in_languages, count, hiddenLanguages.size)
                },
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = stringResource(
                    if (onlyLanguage != null) {
                        TLMR.strings.extensions_show_language
                    } else {
                        TLMR.strings.extensions_choose_languages
                    },
                ),
                color = MaterialTheme.colorScheme.accent,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}
