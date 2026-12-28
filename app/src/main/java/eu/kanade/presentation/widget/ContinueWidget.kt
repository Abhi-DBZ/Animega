package eu.kanade.presentation.widget

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import coil3.asDrawable
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.request.transformations
import coil3.size.Precision
import coil3.size.Scale
import coil3.transform.RoundedCornersTransformation
import dev.icerock.moko.resources.StringResource
import eu.kanade.domain.history.HistoryMedia
import eu.kanade.presentation.history.continueActionLabel
import eu.kanade.presentation.history.continueTitle
import eu.kanade.presentation.home.progressLine
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.core.common.Constants
import eu.kanade.tachiyomi.ui.home.ContinueEntry
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.ui.player.PlayerActivity
import eu.kanade.tachiyomi.ui.reader.ReaderActivity
import eu.kanade.tachiyomi.util.system.dpToPx
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import mihon.app.di.AppGraph
import mihon.app.di.appGraph
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.widget.util.appWidgetBackgroundRadius
import tachiyomi.presentation.widget.util.appWidgetInnerRadius
import androidx.compose.ui.platform.LocalContext as ComposeLocalContext
import tachiyomi.presentation.widget.R as WidgetR

class ContinueWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget
        get() = ContinueWidget()
}

/** What was watched or read last, to go on with it from the phone's home screen. */
class ContinueWidget : GlanceAppWidget() {

    override val sizeMode = SizeMode.Responsive(setOf(SmallSize, LargeSize))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val graph = context.appGraph
        val usesExternalPlayer = graph.playerPreferences.alwaysUseExternalPlayer().get()
        val states = graph.widgetStates(context)
        val firstState = states.first()
        provideContent {
            val state by states.collectAsState(firstState)
            // The texts come from the app, which looks for the context of its own pages
            CompositionLocalProvider(ComposeLocalContext provides context) {
                when (val current = state) {
                    State.Locked -> WidgetMessage(MR.strings.appwidget_unavailable_locked)
                    State.Empty -> WidgetMessage(TLMR.strings.continue_widget_empty)
                    is State.Title -> WidgetTitle(current, usesExternalPlayer)
                }
            }
        }
    }

    private sealed interface State {
        /** The app has a lock, so nothing of it is shown outside. */
        data object Locked : State
        data object Empty : State
        data class Title(val item: ContinueEntry, val cover: Bitmap?) : State
    }

    private fun AppGraph.widgetStates(context: Context): Flow<State> = combine(
        securityPreferences.useAuthenticator.changes(),
        getContinueEntries.subscribe().map { it.firstOrNull() }.distinctUntilChanged(),
    ) { isLocked, item ->
        when {
            isLocked -> State.Locked
            item == null -> State.Empty
            else -> State.Title(item, loadCover(context, item.entry.coverData))
        }
    }
        .flowOn(Dispatchers.IO)

    private suspend fun loadCover(context: Context, data: Any): Bitmap? {
        val request = ImageRequest.Builder(context)
            .data(data)
            .size(LargeCoverSize.width.value.toInt().dpToPx, LargeCoverSize.height.value.toInt().dpToPx)
            .precision(Precision.EXACT)
            .scale(Scale.FILL)
            // The home screen is another app and can't use a picture that only is on the graphics chip
            .allowHardware(false)
            .apply {
                // Newer versions of Android cut the corners themselves
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                    val radius = context.resources.getDimension(WidgetR.dimen.appwidget_inner_radius)
                    transformations(RoundedCornersTransformation(radius))
                }
            }
            .build()
        return context.imageLoader.execute(request).image?.asDrawable(context.resources)?.toBitmap()
    }

    @Composable
    private fun WidgetMessage(textRes: StringResource) {
        val context = LocalContext.current
        Box(
            modifier = widgetModifier()
                .clickable(actionStartActivity(Intent(context, MainActivity::class.java)))
                .padding(12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(textRes),
                style = TextStyle(color = contentColor(), fontSize = 13.sp, textAlign = TextAlign.Center),
            )
        }
    }

    @Composable
    private fun WidgetTitle(state: State.Title, usesExternalPlayer: Boolean) {
        val context = LocalContext.current
        val isLarge = LocalSize.current.height >= LargeSize.height
        val (media, entry) = state.item
        val openTitle = titleIntent(context, state.item)
        Row(
            modifier = widgetModifier()
                .clickable(actionStartActivity(openTitle))
                .padding(if (isLarge) 12.dp else 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WidgetCover(cover = state.cover, size = if (isLarge) LargeCoverSize else SmallCoverSize)
            Column(
                modifier = GlanceModifier
                    .defaultWeight()
                    .padding(horizontal = 12.dp),
            ) {
                if (isLarge) {
                    Text(
                        text = media.continueTitle(),
                        style = TextStyle(color = contentColor(), fontSize = 12.sp),
                        maxLines = 1,
                    )
                }
                Text(
                    text = entry.title,
                    style = TextStyle(
                        color = contentColor(),
                        fontSize = if (isLarge) 16.sp else 14.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = if (isLarge) 2 else 1,
                )
                Text(
                    text = progressLine(state.item),
                    style = TextStyle(color = contentColor(), fontSize = 12.sp),
                    maxLines = 1,
                )
                val progress = entry.progress?.fraction
                if (isLarge && progress != null) {
                    Spacer(modifier = GlanceModifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = progress,
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .height(4.dp),
                        color = contentColor(),
                        backgroundColor = ColorProvider(Color.Gray.copy(alpha = 0.35f)),
                    )
                }
            }
            // Another player gets its video from the page of the anime
            val opensPage = media == HistoryMedia.Anime && usesExternalPlayer
            PlayButton(
                item = state.item,
                intent = if (opensPage) openTitle else itemIntent(context, state.item),
            )
        }
    }

    @Composable
    private fun WidgetCover(cover: Bitmap?, size: DpSize) {
        Image(
            provider = cover?.let { ImageProvider(it) } ?: ImageProvider(WidgetR.drawable.appwidget_cover_error),
            contentDescription = null,
            modifier = GlanceModifier
                .size(size.width, size.height)
                .appWidgetInnerRadius(),
            contentScale = ContentScale.Crop,
        )
    }

    @Composable
    private fun PlayButton(item: ContinueEntry, intent: Intent) {
        Box(
            modifier = GlanceModifier
                .size(48.dp)
                .background(ImageProvider(R.drawable.continue_widget_button))
                .clickable(actionStartActivity(intent)),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                provider = ImageProvider(
                    when (item.media) {
                        HistoryMedia.Anime -> R.drawable.ic_play_arrow_24dp
                        HistoryMedia.Manga -> R.drawable.ic_book_24dp
                    },
                ),
                contentDescription = item.media.continueActionLabel(),
                modifier = GlanceModifier.size(24.dp),
                colorFilter = ColorFilter.tint(containerColor()),
            )
        }
    }
}

private val SmallSize = DpSize(width = 180.dp, height = 50.dp)
private val LargeSize = DpSize(width = 180.dp, height = 110.dp)
private val SmallCoverSize = DpSize(width = 32.dp, height = 48.dp)
private val LargeCoverSize = DpSize(width = 64.dp, height = 96.dp)

private fun widgetModifier() = GlanceModifier
    .fillMaxSize()
    .background(ImageProvider(WidgetR.drawable.appwidget_background))
    .appWidgetBackground()
    .appWidgetBackgroundRadius()

@SuppressLint("RestrictedApi")
private fun contentColor() = ColorProvider(WidgetR.color.appwidget_on_secondary_container)

@SuppressLint("RestrictedApi")
private fun containerColor() = ColorProvider(WidgetR.color.appwidget_secondary_container)

private fun titleIntent(context: Context, item: ContinueEntry): Intent {
    return Intent(context, MainActivity::class.java).apply {
        when (item.media) {
            HistoryMedia.Anime -> {
                action = Constants.SHORTCUT_ANIME
                putExtra(Constants.ANIME_EXTRA, item.entry.titleId)
            }

            HistoryMedia.Manga -> {
                action = Constants.SHORTCUT_MANGA
                putExtra(Constants.MANGA_EXTRA, item.entry.titleId)
            }
        }
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        addDistinctCategory(item.entry.titleId)
    }
}

/** Goes on with the episode or chapter itself. */
private fun itemIntent(context: Context, item: ContinueEntry): Intent {
    val entry = item.entry
    return when (item.media) {
        HistoryMedia.Anime -> PlayerActivity.newIntent(context, entry.titleId, entry.itemId)
        HistoryMedia.Manga -> ReaderActivity.newIntent(context, entry.titleId, entry.itemId)
    }.apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        addDistinctCategory(entry.itemId)
    }
}

/** Android ignores new extras if nothing else has changed, see https://issuetracker.google.com/issues/238793260 */
private fun Intent.addDistinctCategory(id: Long) = addCategory(id.toString())
