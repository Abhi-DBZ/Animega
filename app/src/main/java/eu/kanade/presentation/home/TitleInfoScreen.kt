package eu.kanade.presentation.home

import android.text.format.DateFormat
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SmartDisplay
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import coil3.compose.AsyncImage
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import eu.kanade.domain.history.HistoryMedia
import eu.kanade.presentation.components.LocalCoverFlights
import eu.kanade.presentation.components.aniListCoverTitle
import eu.kanade.presentation.components.arrivingCover
import eu.kanade.presentation.components.calendar.rememberToday
import eu.kanade.presentation.entries.components.ItemCover
import eu.kanade.tachiyomi.data.anilist.AniListInfo
import eu.kanade.tachiyomi.data.home.AniListMedia
import eu.kanade.tachiyomi.data.reminder.nextReminder
import eu.kanade.tachiyomi.data.reminder.toLocalDate
import eu.kanade.tachiyomi.ui.home.TitleInfoScreenModel
import eu.kanade.tachiyomi.ui.home.TitleInfoScreenModel.State
import eu.kanade.tachiyomi.util.system.openInBrowser
import eu.kanade.tachiyomi.util.system.toShareIntent
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toJavaLocalDate
import mihon.app.di.appGraph
import mihon.core.navigation.AnimeRoute
import mihon.core.navigation.GenreRoute
import mihon.core.navigation.GlobalAnimeSearchRoute
import mihon.core.navigation.GlobalMangaSearchRoute
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.MangaRoute
import mihon.core.navigation.TitleInfoRoute
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.TextButton
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.screens.EmptyScreenAction
import tachiyomi.presentation.core.theme.accent
import java.time.format.DateTimeFormatter

/** What AniList says about a title that doesn't have to be in the library or in any extension. */
@Composable
fun TitleInfoScreen(id: Long, media: HistoryMedia) {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val screenModel = assistedMetroViewModel<TitleInfoScreenModel, TitleInfoScreenModel.Factory> { create(id, media) }
    val state by screenModel.state.collectAsState()
    val loaded = state as? State.Loaded

    LaunchedEffect(Unit) { screenModel.refreshLibraryId() }

    Surface(color = MaterialTheme.colorScheme.surface) {
        Box {
            if (state == State.Failed) {
                EmptyScreen(
                    stringRes = TLMR.strings.title_search_failed,
                    actions = listOf(
                        EmptyScreenAction(MR.strings.action_retry, Icons.Outlined.Refresh, screenModel::load),
                    ),
                    icon = Icons.Outlined.CloudOff,
                    heading = TLMR.strings.source_load_failed,
                )
            } else {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .navigationBarsPadding()
                        .padding(bottom = 16.dp),
                ) {
                    // There from the start, so the cover that was touched has a place to move to
                    InfoHeader(id = id, info = loaded?.info, media = media)
                    if (loaded != null) {
                        TitleInfo(info = loaded.info, media = media, libraryId = loaded.libraryId)
                    } else {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .padding(top = 48.dp),
                        )
                    }
                }
            }
            Row(
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                FilledTonalIconButton(onClick = navigator::pop) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = stringResource(MR.strings.action_bar_up_description),
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                val siteUrl = loaded?.info?.details?.siteUrl
                if (siteUrl != null) {
                    FilledTonalIconButton(
                        onClick = {
                            context.startActivity(siteUrl.toUri().toShareIntent(context, type = "text/plain"))
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = stringResource(MR.strings.action_share),
                        )
                    }
                }
            }
        }
    }
}

/** Everything below the header. */
@Composable
private fun ColumnScope.TitleInfo(info: AniListInfo, media: HistoryMedia, libraryId: Long?) {
    val navigator = LocalNavigator.current
    val title = info.media.title

    fun searchExtensions() {
        navigator.push(
            when (media) {
                HistoryMedia.Anime -> GlobalAnimeSearchRoute(title, titles = info.media.allTitles)
                HistoryMedia.Manga -> GlobalMangaSearchRoute(title, titles = info.media.allTitles)
            },
        )
    }

    fun openLibrary(id: Long) {
        navigator.push(if (media == HistoryMedia.Anime) AnimeRoute(id) else MangaRoute(id))
    }

    val canSearch = libraryId == null && info.isReleased
    Column(
        modifier = Modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        InfoActions(
            info = info,
            media = media,
            onOpenLibrary = libraryId?.let { { openLibrary(it) } },
            onSearchExtensions = ::searchExtensions.takeIf { canSearch },
        )
        InfoFacts(info)
        if (info.details.genres.isNotEmpty()) {
            GenreChips(
                genres = info.details.genres,
                onClick = { navigator.push(GenreRoute(it, anime = media == HistoryMedia.Anime)) },
            )
        }
        info.description?.let { Story(it) }
    }
    val related = info.related
    if (related.isNotEmpty()) {
        HomeSectionHeader(title = stringResource(TLMR.strings.title_info_related))
        PosterRow(
            place = "related",
            posters = related.distinctBy { it.second.id }.map { (relation, item) ->
                item.toRelatedPoster(relation) {
                    navigator.push(TitleInfoRoute(item.id, anime = item.type != "MANGA"))
                }
            },
        )
    }
    if (!canSearch) {
        TextButton(
            onClick = ::searchExtensions,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = 16.dp),
        ) {
            Text(text = stringResource(TLMR.strings.title_info_search_extensions))
        }
    }
}

/** @param info null while it's loading. Until then only the cover is known, if the page was opened from one. */
@Composable
private fun InfoHeader(id: Long, info: AniListInfo?, media: HistoryMedia) {
    val surface = MaterialTheme.colorScheme.surface
    val coverTitle = aniListCoverTitle(id)
    val coverFlights = LocalCoverFlights.current
    val touchedCover = remember(coverTitle) { coverFlights?.coverOf(coverTitle) }
    val cover = info?.media?.coverUrl ?: touchedCover
    Box {
        AsyncImage(
            model = info?.media?.bannerImage ?: cover,
            contentDescription = null,
            modifier = Modifier
                .fillMaxWidth()
                .height(HEADER_HEIGHT),
            contentScale = ContentScale.Crop,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(HEADER_HEIGHT)
                .background(Brush.verticalGradient(listOf(surface.copy(alpha = 0.3f), surface))),
        )
        Row(
            modifier = Modifier
                .statusBarsPadding()
                .padding(start = 16.dp, top = 80.dp, end = 16.dp, bottom = 20.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ItemCover.Book(
                data = cover,
                modifier = Modifier
                    .arrivingCover(coverTitle)
                    .width(120.dp),
                contentDescription = info?.media?.title.orEmpty(),
                shape = RoundedCornerShape(22.dp),
            )
            if (info != null) {
                HeaderText(info = info, media = media, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun HeaderText(info: AniListInfo, media: HistoryMedia, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        val status = statusLabel(info.details.status, media)
        if (status != null) {
            Text(
                text = status,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.accent,
            )
        }
        Text(
            text = info.media.title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = sizeLabel(info),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        info.studio?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun statusLabel(status: String?, media: HistoryMedia): String? {
    val textRes = when (status) {
        "NOT_YET_RELEASED" -> TLMR.strings.home_coming_soon

        "RELEASING" -> if (media == HistoryMedia.Anime) {
            TLMR.strings.title_info_airing
        } else {
            TLMR.strings.title_info_publishing
        }

        "FINISHED" -> TLMR.strings.title_info_finished

        "CANCELLED" -> TLMR.strings.title_info_cancelled

        "HIATUS" -> TLMR.strings.title_info_paused

        else -> return null
    }
    return stringResource(textRes)
}

/** "TV • 12 episodes" */
@Composable
private fun sizeLabel(info: AniListInfo): String {
    val episodes = info.details.episodes?.takeIf { it > 1 }
    val chapters = info.details.chapters?.takeIf { it > 1 }
    return listOfNotNull(
        info.media.format?.replace('_', ' '),
        episodes?.let { stringResource(TLMR.strings.title_info_episodes, it) },
        chapters?.let { stringResource(TLMR.strings.title_info_chapters, it) },
    ).joinToString(" • ")
}

/** What to do with the title, the most useful of it on a line of its own. */
@Composable
private fun InfoActions(
    info: AniListInfo,
    media: HistoryMedia,
    onOpenLibrary: (() -> Unit)?,
    onSearchExtensions: (() -> Unit)?,
) {
    val context = LocalContext.current
    val reminder = remember(info) { info.nextReminder(media) }
    val reminders by remember { context.appGraph.airingReminders.changes() }.collectAsState(emptyList())
    val toggleReminder = rememberReminderToggle()
    val trailerUrl = info.trailerUrl

    when {
        onOpenLibrary != null -> InfoButton(
            icon = Icons.Outlined.CollectionsBookmark,
            text = stringResource(TLMR.strings.title_info_open_library),
            onClick = onOpenLibrary,
            modifier = Modifier.fillMaxWidth(),
            isMain = true,
        )

        onSearchExtensions != null -> InfoButton(
            icon = if (media == HistoryMedia.Anime) {
                Icons.Outlined.PlayArrow
            } else {
                Icons.AutoMirrored.Outlined.MenuBook
            },
            text = stringResource(
                if (media == HistoryMedia.Anime) TLMR.strings.title_info_watch else TLMR.strings.title_info_read,
            ),
            onClick = onSearchExtensions,
            modifier = Modifier.fillMaxWidth(),
            isMain = true,
        )
    }
    if (reminder == null && trailerUrl == null) return
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (reminder != null) {
            val isSet = reminders.any { it.mediaId == reminder.mediaId && it.episode == reminder.episode }
            InfoButton(
                icon = if (isSet) Icons.Filled.NotificationsActive else Icons.Outlined.NotificationsNone,
                text = stringResource(if (isSet) TLMR.strings.reminder_added else TLMR.strings.reminder_add),
                onClick = { toggleReminder(reminder) },
                modifier = Modifier.weight(1.3f),
                isMain = onOpenLibrary == null && onSearchExtensions == null,
            )
        }
        if (trailerUrl != null) {
            InfoButton(
                icon = Icons.Outlined.SmartDisplay,
                text = stringResource(TLMR.strings.title_info_trailer),
                onClick = { context.openInBrowser(trailerUrl) },
                modifier = Modifier.weight(1f),
                isMain = false,
            )
        }
    }
}

@Composable
private fun InfoButton(
    icon: ImageVector,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier,
    isMain: Boolean,
) {
    val label: @Composable RowScope.() -> Unit = {
        Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = text, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    val sized = modifier.heightIn(min = 52.dp)
    if (isMain) {
        Button(onClick = onClick, modifier = sized, content = label)
    } else {
        FilledTonalButton(onClick = onClick, modifier = sized, content = label)
    }
}

/** When it starts or goes on, and what others think of it. */
@Composable
private fun InfoFacts(info: AniListInfo) {
    val facts = listOfNotNull(startFact(info), waitFact(info), scoreFact(info))
    if (facts.isEmpty()) return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(22.dp))
            .padding(horizontal = 8.dp, vertical = 14.dp),
    ) {
        facts.forEach { (value, label) ->
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun startFact(info: AniListInfo): Pair<String, String>? {
    if (info.isReleased) {
        return info.media.startDate?.year?.let { it.toString() to stringResource(TLMR.strings.title_info_started) }
    }
    val day = info.media.startDate?.toLocalDate()
    val locale = LocalLocale.current.platformLocale
    val label = if (day != null) {
        remember(day, locale) {
            DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "dMMM"), locale)
                .format(day.toJavaLocalDate())
        }
    } else {
        startLabel(info.media.startDate)
    }
    return label?.let { it to stringResource(TLMR.strings.title_info_starts) }
}

@Composable
private fun waitFact(info: AniListInfo): Pair<String, String>? {
    val next = info.media.nextAiringEpisode
    if (info.isReleased && next != null) {
        return airingIn(next) to stringResource(AYMR.strings.display_mode_episode, next.episode.toString())
    }
    val days = info.media.startDate?.toLocalDate()?.let { rememberToday().daysUntil(it) }?.takeIf { it > 0 }
    if (info.isReleased || days == null) return null
    val value = if (days == 1) {
        stringResource(TLMR.strings.title_info_one_day)
    } else {
        stringResource(TLMR.strings.title_info_days, days)
    }
    return value to stringResource(TLMR.strings.title_info_left)
}

@Composable
private fun scoreFact(info: AniListInfo): Pair<String, String>? {
    return info.media.averageScore?.let { "$it%" to stringResource(TLMR.strings.title_info_score) }
}

@Composable
private fun GenreChips(genres: List<String>, onClick: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        genres.forEach { genre ->
            SuggestionChip(
                onClick = { onClick(genre) },
                label = { Text(text = genre) },
                shape = CircleShape,
                colors = SuggestionChipDefaults.suggestionChipColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    labelColor = MaterialTheme.colorScheme.onSurface,
                ),
                border = null,
            )
        }
    }
}

/** The first lines of the story, a tap shows all of it. */
@Composable
private fun Story(text: String) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    Text(
        text = text,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(interactionSource = null, indication = null) { isExpanded = !isExpanded }
            .animateContentSize(),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = if (isExpanded) Int.MAX_VALUE else STORY_LINES,
        overflow = TextOverflow.Ellipsis,
    )
}

private fun AniListMedia.toRelatedPoster(relation: String, onClick: () -> Unit) = Poster(
    id = id,
    title = title,
    subtitle = relation,
    cover = coverUrl,
    coverTitle = aniListCoverTitle(id),
    onClick = onClick,
)

private val HEADER_HEIGHT = 280.dp
private const val STORY_LINES = 4
