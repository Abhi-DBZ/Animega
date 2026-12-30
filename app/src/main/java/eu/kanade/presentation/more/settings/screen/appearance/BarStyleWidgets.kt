package eu.kanade.presentation.more.settings.screen.appearance

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import eu.kanade.domain.ui.model.BarStyle
import eu.kanade.domain.ui.model.BarTab
import eu.kanade.domain.ui.model.rememberBarTabs
import eu.kanade.presentation.components.BarTools
import eu.kanade.presentation.entries.components.ItemCover
import eu.kanade.tachiyomi.ui.home.BarStage
import eu.kanade.tachiyomi.ui.home.HomeBar
import eu.kanade.tachiyomi.ui.home.HomeBarTabs
import eu.kanade.tachiyomi.ui.home.TopLevelRoute
import mihon.app.di.appGraph
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Check
import mihon.icons.materialsymbols.rounded.MoreVert
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.domain.entries.EntryCover
import tachiyomi.domain.entries.anime.model.asAnimeCover
import tachiyomi.domain.entries.manga.model.asMangaCover
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.accent
import tachiyomi.presentation.core.util.collectAsState

/** The chosen style with everything else that is set for the bar. */
@Composable
internal fun ChosenBarPreview() {
    val context = LocalContext.current
    val preferences = remember(context) { context.appGraph.uiPreferences }
    val style by preferences.barStyle.collectAsState()
    val hasGlass by preferences.barHasGlass.collectAsState()

    Column(modifier = Modifier.padding(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 8.dp)) {
        BarStylePicture(
            style = style,
            covers = rememberSomeCovers(),
            hasGlass = hasGlass,
            modifier = Modifier
                .fillMaxWidth()
                .height(168.dp)
                .clip(RoundedCornerShape(22.dp))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp)),
        )
        Text(
            text = stringResource(style.summaryRes),
            modifier = Modifier.padding(start = 4.dp, top = 8.dp, end = 4.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
            minLines = 2,
        )
    }
}

/** The chosen style next to the title of its page. */
@Composable
internal fun ChosenBarThumbnail() {
    val context = LocalContext.current
    val style by remember(context) { context.appGraph.uiPreferences.barStyle }.collectAsState()
    BarStylePicture(
        style = style,
        covers = rememberSomeCovers(),
        modifier = Modifier
            .size(width = 112.dp, height = 66.dp)
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
    )
}

@Composable
internal fun BarStylePicker(value: BarStyle, onChange: (BarStyle) -> Unit) {
    val covers = rememberSomeCovers()
    Column(
        modifier = Modifier
            .padding(12.dp)
            .selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        BarStyle.entries.chunked(2).fastForEach { styles ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                styles.fastForEach { style ->
                    BarStyleOption(
                        style = style,
                        covers = covers,
                        isSelected = style == value,
                        onClick = { onChange(style) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun BarStyleOption(
    style: BarStyle,
    covers: List<EntryCover>,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(16.dp)
    Box(modifier = modifier) {
        Column {
            BarStylePicture(
                style = style,
                covers = covers,
                isFolded = style == BarStyle.FOLDING,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .clip(shape)
                    .border(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) colors.accent else colors.outlineVariant,
                        shape = shape,
                    ),
            )
            Row(
                modifier = Modifier.padding(start = 6.dp, top = 6.dp, end = 6.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(style.titleRes),
                    modifier = Modifier.weight(1f),
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (isSelected) {
                    Icon(
                        imageVector = MaterialSymbols.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = colors.accent,
                    )
                }
            }
        }
        // On top, as the picture has the real buttons in it
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(shape)
                .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick),
        )
    }
}

/** The real bar at the end of a small page. Everything in it is drawn as if the page was as wide as a phone. */
@Composable
private fun BarStylePicture(
    style: BarStyle,
    covers: List<EntryCover>,
    modifier: Modifier = Modifier,
    hasGlass: Boolean = false,
    isFolded: Boolean = false,
) {
    val context = LocalContext.current
    val alwaysShowLabel by remember(context) { context.appGraph.uiPreferences.bottomBarLabels }.collectAsState()
    val routes = rememberBarTabs().inBar
    val tabs = remember(routes) {
        HomeBarTabs(routes = routes, open = TopLevelRoute.AnimeLibrary, onOpen = {}, onReselect = {})
    }
    BoxWithConstraints(
        modifier = modifier
            .clearAndSetSemantics {}
            .focusProperties { canFocus = false },
    ) {
        val scale = maxWidth / PhoneWidth
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density * scale, fontScale = 1f)) {
            BarStage(
                hasGlass = hasGlass,
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                bar = {
                    HomeBar(
                        style = style,
                        tabs = tabs,
                        tools = PictureTools,
                        onSearch = {},
                        alwaysShowLabel = alwaysShowLabel,
                        modifier = Modifier.align(Alignment.BottomCenter),
                        isFolded = isFolded,
                        windowInsets = WindowInsets(0),
                    )
                },
            ) {
                PictureCovers(covers)
            }
        }
        // Keeps touches off the buttons of the picture, but not off what it is in
        Box(modifier = Modifier.matchParentSize().pointerInput(Unit) {})
    }
}

@Composable
private fun PictureCovers(covers: List<EntryCover>) {
    Column(
        modifier = Modifier
            .wrapContentHeight(align = Alignment.Top, unbounded = true)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        repeat(COVER_ROWS) { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                repeat(COVERS_PER_ROW) { column ->
                    val cover = covers.getOrNull(row * COVERS_PER_ROW + column)
                    val coverModifier = Modifier.weight(1f)
                    val shape = RoundedCornerShape(12.dp)
                    if (cover != null) {
                        ItemCover.Book(data = cover, modifier = coverModifier, shape = shape)
                    } else {
                        Box(
                            modifier = coverModifier
                                .aspectRatio(ItemCover.Book.ratio)
                                .background(MaterialTheme.colorScheme.secondaryContainer, shape),
                        )
                    }
                }
            }
        }
    }
}

/** Covers from the library, or fewer if there aren't that many. */
@Composable
private fun rememberSomeCovers(): List<EntryCover> {
    val appGraph = LocalContext.current.appGraph
    val covers by produceState(initialValue = emptyList<EntryCover>()) {
        val count = COVER_ROWS * COVERS_PER_ROW
        value = withIOContext {
            val anime = appGraph.getLibraryAnime.await().map { it.anime }.distinctBy { it.id }.take(count)
            val manga = appGraph.getLibraryManga.await().map { it.manga }.distinctBy { it.id }.take(count)
            (anime.map { it.asAnimeCover() } + manga.map { it.asMangaCover() }).take(count)
        }
    }
    return covers
}

@Composable
internal fun BarTabsPicker(shown: List<TopLevelRoute>, onToggle: (BarTab) -> Unit) {
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        BarTab.entries.fastForEach { tab ->
            val isShown = tab.route in shown
            val options = tab.route.options(isSelected = isShown)
            val iconModifier = Modifier.size(FilterChipDefaults.IconSize)
            FilterChip(
                selected = isShown,
                onClick = { onToggle(tab) },
                label = { Text(text = options.title) },
                enabled = !tab.isFixed,
                leadingIcon = {
                    Icon(painter = options.icon, contentDescription = null, modifier = iconModifier)
                },
                trailingIcon = if (tab.isFixed) {
                    { Icon(imageVector = Icons.Outlined.Lock, contentDescription = null, modifier = iconModifier) }
                } else {
                    null
                },
            )
        }
    }
}

private val PictureTools = BarTools(
    isSearching = false,
    hasActiveFilters = false,
    onSearch = {},
    onClickFilter = {},
    menu = {
        IconButton(onClick = {}) {
            Icon(imageVector = MaterialSymbols.Rounded.MoreVert, contentDescription = null)
        }
    },
)

private val PhoneWidth = 360.dp
private const val COVER_ROWS = 2
private const val COVERS_PER_ROW = 3
