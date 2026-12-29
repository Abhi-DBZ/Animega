package eu.kanade.presentation.reader

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.entries.components.ItemCover
import eu.kanade.presentation.theme.TachiyomiPreviewTheme
import eu.kanade.tachiyomi.data.database.models.manga.toDomainChapter
import eu.kanade.tachiyomi.ui.reader.model.ChapterTransition
import eu.kanade.tachiyomi.ui.reader.model.ReaderChapter
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.automirroredrounded.ArrowForward
import mihon.icons.materialsymbols.rounded.Info
import mihon.icons.materialsymbols.rounded.Warning
import mihon.icons.materialsymbols.roundedfilled.CheckCircle
import tachiyomi.domain.entries.manga.model.MangaCover
import tachiyomi.domain.items.chapter.model.Chapter
import tachiyomi.domain.items.chapter.service.calculateChapterGap
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.accent

/**
 * What is between two chapters.
 *
 * @param cover the cover of the manga, null while it isn't known.
 * @param onReadOn goes to the next chapter, null while that isn't possible.
 * @param onButtonPressChange tells the viewer to leave touches alone while the button is pressed.
 */
@Composable
fun ChapterTransition(
    transition: ChapterTransition,
    currChapterDownloaded: Boolean,
    goingToChapterDownloaded: Boolean,
    cover: MangaCover? = null,
    onReadOn: (() -> Unit)? = null,
    onButtonPressChange: (pressed: Boolean) -> Unit = {},
) {
    val currChapter = transition.from.chapter.toDomainChapter()
    val goingToChapter = transition.to?.chapter?.toDomainChapter()

    ProvideTextStyle(MaterialTheme.typography.bodyMedium) {
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            when (transition) {
                is ChapterTransition.Prev -> {
                    if (goingToChapter != null) {
                        ChapterCard(
                            label = stringResource(MR.strings.action_previous_chapter),
                            chapter = goingToChapter,
                            downloaded = goingToChapterDownloaded,
                            cover = cover,
                        )
                        GapWarning(calculateChapterGap(currChapter, goingToChapter))
                    } else {
                        NoChapterNotification(text = stringResource(MR.strings.transition_no_previous))
                    }
                    if (currChapter != null) {
                        CurrentChapter(
                            label = stringResource(MR.strings.transition_current),
                            chapter = currChapter,
                            downloaded = currChapterDownloaded,
                        )
                    }
                }

                is ChapterTransition.Next -> {
                    if (currChapter != null) {
                        CurrentChapter(
                            label = stringResource(TLMR.strings.reader_finished),
                            chapter = currChapter,
                            downloaded = currChapterDownloaded,
                            isFinished = true,
                        )
                    }
                    if (goingToChapter != null) {
                        GapWarning(calculateChapterGap(goingToChapter, currChapter))
                        ChapterCard(
                            label = stringResource(MR.strings.action_next_chapter),
                            chapter = goingToChapter,
                            downloaded = goingToChapterDownloaded,
                            cover = cover,
                        ) {
                            ReadOnButton(onClick = onReadOn, onPressChange = onButtonPressChange)
                        }
                        Text(
                            text = stringResource(TLMR.strings.reader_keep_swiping),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        NoChapterNotification(text = stringResource(MR.strings.transition_no_next))
                    }
                }
            }
        }
    }
}

/** The chapter on the reader's side of the transition, as a small row. */
@Composable
private fun CurrentChapter(label: String, chapter: Chapter, downloaded: Boolean, isFinished: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isFinished) {
            Icon(
                imageVector = MaterialSymbols.RoundedFilled.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.accent,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = chapter.name,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            ChapterDetails(scanlator = chapter.scanlator, downloaded = downloaded)
        }
    }
}

/** The chapter on the other side of the transition. */
@Composable
private fun ChapterCard(
    label: String,
    chapter: Chapter,
    downloaded: Boolean,
    cover: MangaCover?,
    action: @Composable (() -> Unit)? = null,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (cover != null) {
                    ItemCover.Book(
                        data = cover,
                        modifier = Modifier.width(60.dp),
                        shape = RoundedCornerShape(12.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.accent,
                    )
                    Text(
                        text = chapter.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    ChapterDetails(scanlator = chapter.scanlator, downloaded = downloaded)
                }
            }
            action?.invoke()
        }
    }
}

@Composable
private fun ChapterDetails(scanlator: String?, downloaded: Boolean) {
    val details = listOfNotNull(
        scanlator?.takeIf { it.isNotBlank() },
        stringResource(MR.strings.label_downloaded).takeIf { downloaded },
    )
    if (details.isEmpty()) return
    Text(
        text = details.joinToString(" · "),
        modifier = Modifier.padding(top = 2.dp),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun ReadOnButton(onClick: (() -> Unit)?, onPressChange: (pressed: Boolean) -> Unit) {
    Button(
        onClick = { onClick?.invoke() },
        enabled = onClick != null,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .reportPress(onPressChange),
    ) {
        Text(text = stringResource(TLMR.strings.reader_read_on), maxLines = 1)
        Icon(
            imageVector = MaterialSymbols.AutoMirroredRounded.ArrowForward,
            contentDescription = null,
            modifier = Modifier
                .padding(start = 8.dp)
                .size(20.dp),
        )
    }
}

@Composable
private fun GapWarning(chapterGap: Int) {
    if (chapterGap > 0) ChapterGapWarning(gapCount = chapterGap)
}

@Composable
private fun NoChapterNotification(
    text: String,
    modifier: Modifier = Modifier,
) {
    OutlinedCard(
        modifier = modifier,
        colors = CardColor,
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = MaterialSymbols.Rounded.Info,
                tint = MaterialTheme.colorScheme.accent,
                contentDescription = null,
            )

            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun ChapterGapWarning(
    gapCount: Int,
    modifier: Modifier = Modifier,
) {
    OutlinedCard(
        modifier = modifier,
        colors = CardColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = MaterialSymbols.Rounded.Warning,
                tint = MaterialTheme.colorScheme.error,
                contentDescription = null,
            )

            Text(
                text = pluralStringResource(
                    MR.plurals.missing_chapters_warning,
                    count = gapCount,
                    gapCount,
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

private val CardColor: CardColors
    @Composable
    get() = CardDefaults.outlinedCardColors(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
    )

private fun previewChapter(name: String, scanlator: String, chapterNumber: Double) = Chapter.create().copy(
    id = 0L,
    mangaId = 0L,
    url = "",
    name = name,
    scanlator = scanlator,
    chapterNumber = chapterNumber,
)
private val FakeChapter = previewChapter(
    name = "Vol.1, Ch.1 - Fake Chapter Title",
    scanlator = "Scanlator Name",
    chapterNumber = 1.0,
)
private val FakeGapChapter = previewChapter(
    name = "Vol.5, Ch.44 - Fake Gap Chapter Title",
    scanlator = "Scanlator Name",
    chapterNumber = 44.0,
)
private val FakeChapterLongTitle = previewChapter(
    name = "Vol.1, Ch.0 - The Mundane Musings of a Metafictional Manga: A Chapter About a Chapter, Featuring" +
        " an Absurdly Long Title and a Surprisingly Normal Day in the Lives of Our Heroes, as They Grapple with the " +
        "Daily Challenges of Existence, from Paying Rent to Finding Love, All While Navigating the Strange World of " +
        "Fictional Realities and Reality-Bending Fiction, Where the Fourth Wall is Always in Danger of Being Broken " +
        "and the Line Between Author and Character is Forever Blurred.",
    scanlator = "Long Long Funny Scanlator Sniper Group Name Reborn",
    chapterNumber = 1.0,
)

@PreviewLightDark
@Composable
private fun TransitionTextPreview() {
    TachiyomiPreviewTheme {
        Surface(modifier = Modifier.padding(48.dp)) {
            ChapterTransition(
                transition = ChapterTransition.Next(
                    ReaderChapter(FakeChapter),
                    ReaderChapter(FakeChapter),
                ),
                currChapterDownloaded = false,
                goingToChapterDownloaded = true,
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun TransitionTextLongTitlePreview() {
    TachiyomiPreviewTheme {
        Surface(modifier = Modifier.padding(48.dp)) {
            ChapterTransition(
                transition = ChapterTransition.Next(
                    ReaderChapter(FakeChapterLongTitle),
                    ReaderChapter(FakeChapter),
                ),
                currChapterDownloaded = true,
                goingToChapterDownloaded = true,
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun TransitionTextWithGapPreview() {
    TachiyomiPreviewTheme {
        Surface(modifier = Modifier.padding(48.dp)) {
            ChapterTransition(
                transition = ChapterTransition.Next(
                    ReaderChapter(FakeChapter),
                    ReaderChapter(FakeGapChapter),
                ),
                currChapterDownloaded = true,
                goingToChapterDownloaded = false,
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun TransitionTextNoNextPreview() {
    TachiyomiPreviewTheme {
        Surface(modifier = Modifier.padding(48.dp)) {
            ChapterTransition(
                transition = ChapterTransition.Next(ReaderChapter(FakeChapter), null),
                currChapterDownloaded = true,
                goingToChapterDownloaded = false,
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun TransitionTextNoPreviousPreview() {
    TachiyomiPreviewTheme {
        Surface(modifier = Modifier.padding(48.dp)) {
            ChapterTransition(
                transition = ChapterTransition.Prev(ReaderChapter(FakeChapter), null),
                currChapterDownloaded = true,
                goingToChapterDownloaded = false,
            )
        }
    }
}
