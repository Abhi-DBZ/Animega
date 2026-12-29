package eu.kanade.presentation.entries.manga.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.graphics.res.animatedVectorResource
import androidx.compose.animation.graphics.res.rememberAnimatedVectorPainter
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.mikepenz.markdown.model.markdownAnnotator
import com.mikepenz.markdown.model.markdownAnnotatorConfig
import com.mikepenz.markdown.utils.getUnescapedTextInNode
import eu.kanade.domain.history.HistoryMedia
import eu.kanade.domain.ui.model.EntryHeader
import eu.kanade.domain.ui.model.rememberEntryHeader
import eu.kanade.presentation.components.DropdownMenu
import eu.kanade.presentation.components.arrivingCover
import eu.kanade.presentation.components.libraryCoverTitle
import eu.kanade.presentation.entries.components.DotSeparatorText
import eu.kanade.presentation.entries.components.EntryActionTile
import eu.kanade.presentation.entries.components.EntryActions
import eu.kanade.presentation.entries.components.EntryArtwork
import eu.kanade.presentation.entries.components.EntryCircleButton
import eu.kanade.presentation.entries.components.EntryContinue
import eu.kanade.presentation.entries.components.EntryDescriptionToggle
import eu.kanade.presentation.entries.components.EntryGenres
import eu.kanade.presentation.entries.components.ItemCover
import eu.kanade.presentation.entries.components.nextUpdateText
import eu.kanade.presentation.entries.components.rememberDaysUntil
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.source.MangaSource
import eu.kanade.tachiyomi.source.manga.getNameForMangaInfo
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.util.system.copyToClipboard
import mihon.app.di.appGraph
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.AttachMoney
import mihon.icons.materialsymbols.rounded.Block
import mihon.icons.materialsymbols.rounded.Brush
import mihon.icons.materialsymbols.rounded.Close
import mihon.icons.materialsymbols.rounded.Done
import mihon.icons.materialsymbols.rounded.DoneAll
import mihon.icons.materialsymbols.rounded.Favorite
import mihon.icons.materialsymbols.rounded.HourglassEmpty
import mihon.icons.materialsymbols.rounded.Pause
import mihon.icons.materialsymbols.rounded.Person
import mihon.icons.materialsymbols.rounded.Public
import mihon.icons.materialsymbols.rounded.Schedule
import mihon.icons.materialsymbols.rounded.Sync
import mihon.icons.materialsymbols.rounded.Warning
import mihon.icons.materialsymbols.roundedfilled.Favorite
import org.intellij.markdown.MarkdownElementTypes
import org.intellij.markdown.MarkdownTokenTypes
import org.intellij.markdown.ast.findChildOfType
import tachiyomi.domain.entries.manga.model.Manga
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.material.DISABLED_ALPHA
import tachiyomi.presentation.core.components.material.TextButton
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.accent
import tachiyomi.presentation.core.util.clickableNoIndication
import tachiyomi.presentation.core.util.collectAsState
import tachiyomi.presentation.core.util.secondaryItemAlpha
import kotlin.math.roundToInt
import kotlin.time.Instant

@Composable
fun MangaInfoBox(
    isTabletUi: Boolean,
    appBarPadding: Dp,
    manga: Manga,
    source: MangaSource,
    isStubSource: Boolean,
    onCoverClick: () -> Unit,
    doSearch: (query: String, global: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    modern: Boolean = false,
    onTagSearch: ((String) -> Unit)? = null,
    badges: @Composable () -> Unit = {},
) {
    // On tablets there is room for the cover next to the list
    val isArtworkHeader = modern && !isTabletUi && rememberEntryHeader() == EntryHeader.ARTWORK
    Box(modifier = modifier) {
        // Backdrop
        if (modern) {
            EntryArtwork(
                data = manga,
                hasBackground = false,
                isMain = isArtworkHeader,
                modifier = Modifier.matchParentSize(),
            )
        } else {
            val backdropGradientColors = listOf(
                Color.Transparent,
                MaterialTheme.colorScheme.background,
            )
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(manga)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            brush = Brush.verticalGradient(colors = backdropGradientColors),
                        )
                    }
                    .blur(4.dp)
                    .alpha(0.2f),
            )
        }

        // Manga & source info
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
            if (!isTabletUi) {
                MangaAndSourceTitlesSmall(
                    modern = modern,
                    onTagSearch = onTagSearch,
                    isArtworkHeader = isArtworkHeader,
                    badges = badges,
                    appBarPadding = appBarPadding,
                    manga = manga,
                    source = source,
                    isStubSource = isStubSource,
                    onCoverClick = onCoverClick,
                    doSearch = doSearch,
                )
            } else {
                MangaAndSourceTitlesLarge(
                    modern = modern,
                    appBarPadding = appBarPadding,
                    manga = manga,
                    source = source,
                    isStubSource = isStubSource,
                    onCoverClick = onCoverClick,
                    doSearch = doSearch,
                )
            }
        }
    }
}

@Composable
fun MangaActionRow(
    favorite: Boolean,
    trackingCount: Int,
    nextUpdate: Instant?,
    isUserIntervalMode: Boolean,
    onAddToLibraryClicked: () -> Unit,
    onWebViewClicked: (() -> Unit)?,
    onWebViewLongClicked: (() -> Unit)?,
    onTrackingClicked: () -> Unit,
    onEditIntervalClicked: (() -> Unit)?,
    onEditCategory: (() -> Unit)?,
    modifier: Modifier = Modifier,
    modern: Boolean = false,
    continueAction: EntryContinue? = null,
) {
    val defaultActionButtonColor = if (modern) {
        MaterialTheme.colorScheme.onSurfaceVariant
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = DISABLED_ALPHA)
    }

    val trackingTitle = if (trackingCount == 0) {
        stringResource(MR.strings.manga_tracking_tab)
    } else {
        pluralStringResource(MR.plurals.num_trackers, count = trackingCount, trackingCount)
    }
    val libraryTitle = stringResource(if (favorite) MR.strings.in_library else MR.strings.add_to_library)
    if (modern && continueAction != null) {
        EntryActions(continueAction = continueAction, modifier = modifier) {
            EntryCircleButton(
                title = libraryTitle,
                isActive = favorite,
                onClick = onAddToLibraryClicked,
                onLongClick = onEditCategory,
            ) {
                CircleIcon(
                    icon = if (favorite) MaterialSymbols.RoundedFilled.Favorite else MaterialSymbols.Rounded.Favorite,
                    isActive = favorite,
                )
            }
            EntryCircleButton(
                title = trackingTitle,
                isActive = trackingCount > 0,
                onClick = onTrackingClicked,
                onLongClick = null,
            ) {
                CircleIcon(
                    icon = if (trackingCount == 0) MaterialSymbols.Rounded.Sync else MaterialSymbols.Rounded.Done,
                    isActive = trackingCount > 0,
                )
            }
            if (onWebViewClicked != null) {
                EntryCircleButton(
                    title = stringResource(MR.strings.action_web_view),
                    isActive = false,
                    onClick = onWebViewClicked,
                    onLongClick = onWebViewLongClicked,
                ) {
                    CircleIcon(icon = MaterialSymbols.Rounded.Public, isActive = false)
                }
            }
        }
        return
    }

    // TODO: show something better when using custom interval
    val nextUpdateDays = rememberDaysUntil(nextUpdate)

    Row(
        modifier = modifier
            .padding(start = 16.dp, top = 8.dp, end = 16.dp)
            .then(if (modern) Modifier.height(IntrinsicSize.Min) else Modifier),
        horizontalArrangement = if (modern) Arrangement.spacedBy(6.dp) else Arrangement.Start,
    ) {
        MangaActionButton(
            modern = modern,
            title = libraryTitle,
            icon = if (favorite) MaterialSymbols.RoundedFilled.Favorite else MaterialSymbols.Rounded.Favorite,
            color = if (favorite) MaterialTheme.colorScheme.accent else defaultActionButtonColor,
            onClick = onAddToLibraryClicked,
            onLongClick = onEditCategory,
        )
        if (!modern || nextUpdateDays != null) {
            MangaActionButton(
                modern = modern,
                title = nextUpdateText(nextUpdateDays),
                icon = MaterialSymbols.Rounded.HourglassEmpty,
                color = if (isUserIntervalMode) MaterialTheme.colorScheme.accent else defaultActionButtonColor,
                onClick = { onEditIntervalClicked?.invoke() },
            )
        }
        MangaActionButton(
            modern = modern,
            title = trackingTitle,
            icon = if (trackingCount == 0) MaterialSymbols.Rounded.Sync else MaterialSymbols.Rounded.Done,
            color = if (trackingCount == 0) defaultActionButtonColor else MaterialTheme.colorScheme.accent,
            onClick = onTrackingClicked,
        )
        if (onWebViewClicked != null) {
            MangaActionButton(
                modern = modern,
                title = stringResource(MR.strings.action_web_view),
                icon = MaterialSymbols.Rounded.Public,
                color = defaultActionButtonColor,
                onClick = onWebViewClicked,
                onLongClick = onWebViewLongClicked,
            )
        }
    }
}

@Composable
private fun CircleIcon(icon: ImageVector, isActive: Boolean) {
    Icon(
        imageVector = icon,
        contentDescription = null,
        modifier = Modifier.size(22.dp),
        tint = if (isActive) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
    )
}

@Composable
fun ExpandableMangaDescription(
    defaultExpandState: Boolean,
    description: String?,
    tagsProvider: () -> List<String>?,
    notes: String,
    onTagSearch: (String) -> Unit,
    onCopyTagToClipboard: (tag: String) -> Unit,
    onEditNotes: () -> Unit,
    modifier: Modifier = Modifier,
    hideCollapsedTags: Boolean = false,
) {
    Column(modifier = modifier) {
        val (expanded, onExpanded) = rememberSaveable {
            mutableStateOf(defaultExpandState)
        }
        val desc =
            description.takeIf { !it.isNullOrBlank() } ?: stringResource(
                MR.strings.description_placeholder,
            )
        MangaSummary(
            description = desc,
            expanded = expanded,
            notes = notes,
            onEditNotesClicked = onEditNotes,
            isCompact = hideCollapsedTags,
            modifier = Modifier
                .padding(top = 8.dp)
                .padding(horizontal = 16.dp)
                .clickableNoIndication { onExpanded(!expanded) },
        )
        val tags = tagsProvider()
        if (!tags.isNullOrEmpty() && (expanded || !hideCollapsedTags)) {
            Box(
                modifier = Modifier
                    .padding(top = 8.dp)
                    .padding(vertical = 12.dp)
                    .animateContentSize(animationSpec = spring())
                    .fillMaxWidth(),
            ) {
                var showMenu by remember { mutableStateOf(false) }
                var tagSelected by remember { mutableStateOf("") }
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false },
                ) {
                    DropdownMenuItem(
                        text = { Text(text = stringResource(MR.strings.action_search)) },
                        onClick = {
                            onTagSearch(tagSelected)
                            showMenu = false
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(text = stringResource(MR.strings.action_copy_to_clipboard)) },
                        onClick = {
                            onCopyTagToClipboard(tagSelected)
                            showMenu = false
                        },
                    )
                }
                if (expanded) {
                    FlowRow(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
                    ) {
                        tags.forEach {
                            TagsChip(
                                modifier = DefaultTagChipModifier,
                                text = it,
                                onClick = {
                                    tagSelected = it
                                    showMenu = true
                                },
                            )
                        }
                    }
                } else {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = MaterialTheme.padding.medium),
                        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
                    ) {
                        items(items = tags) {
                            TagsChip(
                                modifier = DefaultTagChipModifier,
                                text = it,
                                onClick = {
                                    tagSelected = it
                                    showMenu = true
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MangaAndSourceTitlesLarge(
    modern: Boolean,
    appBarPadding: Dp,
    manga: Manga,
    source: MangaSource,
    isStubSource: Boolean,
    onCoverClick: () -> Unit,
    doSearch: (query: String, global: Boolean) -> Unit,
) {
    // KMK -->
    val context = LocalContext.current
    val uiPreferences = remember { context.appGraph.uiPreferences }
    val panoramaCover by uiPreferences.usePanoramaCoverMangaInfo.collectAsState()
    val usePanoramaCover = panoramaCover && !modern
    // KMK <--

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, top = appBarPadding + 16.dp, end = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // KMK -->
        if (usePanoramaCover) {
            ItemCover.Thumb(
                modifier = Modifier.fillMaxWidth(),
                data = ImageRequest.Builder(LocalContext.current)
                    .data(manga)
                    .crossfade(true)
                    .build(),
                contentDescription = stringResource(MR.strings.manga_cover),
                onClick = onCoverClick,
            )
        } else {
            // KMK <--
            ItemCover.Book(
                modifier = Modifier
                    .arrivingCover(libraryCoverTitle(HistoryMedia.Manga, manga.id))
                    .fillMaxWidth(0.65f),
                data = ImageRequest.Builder(LocalContext.current)
                    .data(manga)
                    .crossfade(true)
                    .build(),
                contentDescription = stringResource(MR.strings.manga_cover),
                onClick = onCoverClick,
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        MangaContentInfo(
            title = manga.title,
            author = manga.author,
            artist = manga.artist,
            status = manga.status,
            source = source,
            isStubSource = isStubSource,
            doSearch = doSearch,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun MangaAndSourceTitlesSmall(
    modern: Boolean,
    onTagSearch: ((String) -> Unit)?,
    isArtworkHeader: Boolean,
    badges: @Composable () -> Unit,
    appBarPadding: Dp,
    manga: Manga,
    source: MangaSource,
    isStubSource: Boolean,
    onCoverClick: () -> Unit,
    doSearch: (query: String, global: Boolean) -> Unit,
) {
    // KMK -->
    val context = LocalContext.current
    val uiPreferences = remember { context.appGraph.uiPreferences }
    val panoramaCover by uiPreferences.usePanoramaCoverMangaInfo.collectAsState()
    val usePanoramaCover = panoramaCover && !modern
    val topAlignCover by uiPreferences.topAlignCover.collectAsState()
    // KMK <--

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = appBarPadding + 16.dp),
    ) {
        // KMK -->
        if (usePanoramaCover) {
            // Show panoramic cover at full width first
            ItemCover.Thumb(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                data = ImageRequest.Builder(LocalContext.current)
                    .data(manga)
                    .crossfade(true)
                    .build(),
                contentDescription = stringResource(MR.strings.manga_cover),
                onClick = onCoverClick,
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
        // KMK <--

        Row(
            modifier = Modifier
                .then(
                    if (isArtworkHeader) {
                        Modifier
                            .heightIn(min = CardCoverWidth * 3 / 2)
                            .clickableNoIndication(onClick = onCoverClick)
                    } else {
                        Modifier
                    },
                )
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = if (isArtworkHeader) Alignment.Bottom else Alignment.CenterVertically,
        ) {
            // KMK -->
            if (!usePanoramaCover && !isArtworkHeader) {
                // KMK <--
                ItemCover.Book(
                    modifier = Modifier
                        .arrivingCover(libraryCoverTitle(HistoryMedia.Manga, manga.id))
                        .sizeIn(maxWidth = if (modern) CardCoverWidth else 100.dp)
                        .align(if (topAlignCover && !modern) Alignment.Top else Alignment.CenterVertically),
                    data = ImageRequest.Builder(LocalContext.current)
                        .data(manga)
                        .crossfade(true)
                        .build(),
                    contentDescription = stringResource(MR.strings.manga_cover),
                    shape = if (modern) RoundedCornerShape(18.dp) else MaterialTheme.shapes.extraSmall,
                    onClick = onCoverClick,
                )
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                MangaContentInfo(
                    title = manga.title,
                    author = manga.author,
                    artist = manga.artist,
                    status = manga.status,
                    source = source,
                    isStubSource = isStubSource,
                    doSearch = doSearch,
                    modern = modern,
                    titleStyle = if (isArtworkHeader) {
                        MaterialTheme.typography.headlineSmall
                    } else {
                        MaterialTheme.typography.titleLarge
                    },
                )
                if (modern) badges()
            }
        }

        val genres = manga.genre.orEmpty()
        if (modern && onTagSearch != null && genres.isNotEmpty()) {
            EntryGenres(genres = genres, onClick = onTagSearch, modifier = Modifier.padding(top = 12.dp))
        }
    }
}

@Composable
private fun ColumnScope.MangaContentInfo(
    title: String,
    author: String?,
    artist: String?,
    status: Long,
    source: MangaSource,
    isStubSource: Boolean,
    doSearch: (query: String, global: Boolean) -> Unit,
    textAlign: TextAlign? = LocalTextStyle.current.textAlign,
    modern: Boolean = false,
    titleStyle: TextStyle = MaterialTheme.typography.titleLarge,
) {
    val context = LocalContext.current
    Text(
        text = title.ifBlank { stringResource(MR.strings.unknown_title) },
        style = titleStyle,
        fontWeight = if (modern) FontWeight.Bold else null,
        modifier = Modifier.clickableNoIndication(
            onLongClick = {
                if (title.isNotBlank()) {
                    context.copyToClipboard(
                        title,
                        title,
                    )
                }
            },
            onClick = { if (title.isNotBlank()) doSearch(title, true) },
        ),
        textAlign = textAlign,
    )

    Spacer(modifier = Modifier.height(2.dp))

    Row(
        modifier = Modifier.secondaryItemAlpha(),
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!modern) {
            Icon(
                imageVector = MaterialSymbols.Rounded.Person,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
        }
        Text(
            text = author?.takeIf { it.isNotBlank() }
                ?: stringResource(MR.strings.unknown_author),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier
                .clickableNoIndication(
                    onLongClick = {
                        if (!author.isNullOrBlank()) {
                            context.copyToClipboard(
                                author,
                                author,
                            )
                        }
                    },
                    onClick = { if (!author.isNullOrBlank()) doSearch(author, true) },
                ),
            textAlign = textAlign,
        )
    }

    if (!artist.isNullOrBlank() && author != artist) {
        Row(
            modifier = Modifier.secondaryItemAlpha(),
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!modern) {
                Icon(
                    imageVector = MaterialSymbols.Rounded.Brush,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                text = artist,
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier
                    .clickableNoIndication(
                        onLongClick = { context.copyToClipboard(artist, artist) },
                        onClick = { doSearch(artist, true) },
                    ),
                textAlign = textAlign,
            )
        }
    }

    Spacer(modifier = Modifier.height(2.dp))

    Row(
        modifier = Modifier.secondaryItemAlpha(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!modern) {
            Icon(
                imageVector = when (status) {
                    SManga.ONGOING.toLong() -> MaterialSymbols.Rounded.Schedule
                    SManga.COMPLETED.toLong() -> MaterialSymbols.Rounded.DoneAll
                    SManga.LICENSED.toLong() -> MaterialSymbols.Rounded.AttachMoney
                    SManga.PUBLISHING_FINISHED.toLong() -> MaterialSymbols.Rounded.Done
                    SManga.CANCELLED.toLong() -> MaterialSymbols.Rounded.Close
                    SManga.ON_HIATUS.toLong() -> MaterialSymbols.Rounded.Pause
                    else -> MaterialSymbols.Rounded.Block
                },
                contentDescription = null,
                modifier = Modifier
                    .padding(end = 4.dp)
                    .size(16.dp),
            )
        }
        ProvideTextStyle(MaterialTheme.typography.bodyMedium) {
            Text(
                text = when (status) {
                    SManga.ONGOING.toLong() -> stringResource(MR.strings.ongoing)
                    SManga.COMPLETED.toLong() -> stringResource(MR.strings.completed)
                    SManga.LICENSED.toLong() -> stringResource(MR.strings.licensed)
                    SManga.PUBLISHING_FINISHED.toLong() -> stringResource(MR.strings.publishing_finished)
                    SManga.CANCELLED.toLong() -> stringResource(MR.strings.cancelled)
                    SManga.ON_HIATUS.toLong() -> stringResource(MR.strings.on_hiatus)
                    else -> stringResource(MR.strings.unknown)
                },
                overflow = TextOverflow.Ellipsis,
                maxLines = 1,
            )
            DotSeparatorText()
            if (isStubSource) {
                Icon(
                    imageVector = MaterialSymbols.Rounded.Warning,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .size(16.dp),
                    tint = MaterialTheme.colorScheme.error,
                )
            }
            val context = LocalContext.current
            val sourcePreferences = remember { context.appGraph.sourcePreferences }
            Text(
                text = source.getNameForMangaInfo(sourcePreferences),
                modifier = Modifier.clickableNoIndication {
                    doSearch(source.query(), false)
                },
                overflow = TextOverflow.Ellipsis,
                maxLines = 1,
            )
        }
    }
}

private fun MangaSource.query(): String = """src:"$name" lang:$lang""".takeIf { name.isNotBlank() } ?: "srcid:$id"

@Composable
private fun descriptionAnnotator(loadImages: Boolean, linkStyle: SpanStyle) = remember(loadImages, linkStyle) {
    markdownAnnotator(
        annotate = { content, child ->
            if (!loadImages && child.type == MarkdownElementTypes.IMAGE) {
                val inlineLink = child.findChildOfType(MarkdownElementTypes.INLINE_LINK)

                val url = inlineLink?.findChildOfType(MarkdownElementTypes.LINK_DESTINATION)
                    ?.getUnescapedTextInNode(content)
                    ?: inlineLink?.findChildOfType(MarkdownElementTypes.AUTOLINK)
                        ?.findChildOfType(MarkdownTokenTypes.AUTOLINK)
                        ?.getUnescapedTextInNode(content)
                    ?: return@markdownAnnotator false

                val textNode = inlineLink?.findChildOfType(MarkdownElementTypes.LINK_TITLE)
                    ?: inlineLink?.findChildOfType(MarkdownElementTypes.LINK_TEXT)
                val altText = textNode?.findChildOfType(MarkdownTokenTypes.TEXT)
                    ?.getUnescapedTextInNode(content).orEmpty()

                withLink(LinkAnnotation.Url(url = url)) {
                    pushStyle(linkStyle)
                    appendInlineContent(MARKDOWN_INLINE_IMAGE_TAG)
                    append(altText)
                    pop()
                }

                return@markdownAnnotator true
            }

            if (child.type in DISALLOWED_MARKDOWN_TYPES) {
                append(content.substring(child.startOffset, child.endOffset))
                return@markdownAnnotator true
            }

            false
        },
        config = markdownAnnotatorConfig(
            eolAsNewLine = true,
        ),
    )
}

@Composable
private fun MangaSummary(
    description: String,
    notes: String,
    expanded: Boolean,
    onEditNotesClicked: () -> Unit,
    isCompact: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val preferences = remember { context.appGraph.uiPreferences }
    val loadImages = remember { preferences.imagesInDescription.get() }
    val animProgress by animateFloatAsState(
        targetValue = if (expanded) 1f else 0f,
        label = "summary",
    )
    var infoHeight by remember { mutableIntStateOf(0) }
    Layout(
        modifier = modifier.clipToBounds(),
        contents = listOf(
            {
                Text(
                    // Shows at least 3 lines if no notes
                    // when there are notes show 6
                    text = when {
                        notes.isNotBlank() -> "\n\n\n\n\n"
                        isCompact -> "\n"
                        else -> "\n\n"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            {
                Column(
                    modifier = Modifier.onSizeChanged { size ->
                        infoHeight = size.height
                    },
                ) {
                    MangaNotesSection(
                        content = notes,
                        expanded = expanded,
                        onEditNotes = onEditNotesClicked,
                    )
                    SelectionContainer {
                        MarkdownRender(
                            content = description,
                            modifier = Modifier.secondaryItemAlpha(),
                            annotator = descriptionAnnotator(
                                loadImages = loadImages,
                                linkStyle = getMarkdownLinkStyle().toSpanStyle(),
                            ),
                            loadImages = loadImages,
                        )
                    }
                }
            },
            {
                if (isCompact) {
                    EntryDescriptionToggle(isExpanded = expanded)
                } else {
                    val colors = listOf(Color.Transparent, MaterialTheme.colorScheme.background)
                    Box(
                        modifier = Modifier.background(Brush.verticalGradient(colors = colors)),
                        contentAlignment = Alignment.Center,
                    ) {
                        val image = AnimatedImageVector.animatedVectorResource(R.drawable.anim_caret_down)
                        Icon(
                            painter = rememberAnimatedVectorPainter(image, !expanded),
                            contentDescription = stringResource(
                                if (expanded) MR.strings.manga_info_collapse else MR.strings.manga_info_expand,
                            ),
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.background(Brush.radialGradient(colors = colors.asReversed())),
                        )
                    }
                }
            },
        ),
    ) { (shrunk, actual, scrim), constraints ->
        val shrunkHeight = shrunk.single()
            .measure(constraints)
            .height
        val heightDelta = infoHeight - shrunkHeight
        val scrimHeight = 24.dp.roundToPx()

        val actualPlaceable = actual.single()
            .measure(constraints)
        val scrimPlaceable = scrim.single()
            .measure(Constraints.fixed(width = constraints.maxWidth, height = scrimHeight))

        val currentHeight = shrunkHeight + ((heightDelta + scrimHeight) * animProgress).roundToInt()
        layout(constraints.maxWidth, currentHeight) {
            actualPlaceable.place(0, 0)

            val scrimY = currentHeight - scrimHeight
            scrimPlaceable.place(0, scrimY)
        }
    }
}

/** Covers are 2:3. Without the card its height is kept, so the page below starts at the same place. */
private val CardCoverWidth = 108.dp

private val DefaultTagChipModifier = Modifier.padding(vertical = 4.dp)

@Composable
private fun TagsChip(
    text: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
        SuggestionChip(
            modifier = modifier,
            onClick = onClick,
            label = { Text(text = text, style = MaterialTheme.typography.bodySmall) },
        )
    }
}

@Composable
private fun RowScope.MangaActionButton(
    modern: Boolean,
    title: String,
    icon: ImageVector,
    color: Color,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
) {
    if (modern) {
        EntryActionTile(title, color, onClick, onLongClick) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(20.dp),
            )
        }
        return
    }
    TextButton(
        onClick = onClick,
        modifier = Modifier.weight(1f),
        onLongClick = onLongClick,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = title,
                color = color,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}
