package eu.kanade.presentation.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import eu.kanade.domain.history.HistoryMedia

/**
 * Lets a cover move into the page that opens from it, and back again.
 *
 * The same title can be on a page several times, so each cover has a key made of its place and its title. The card that
 * was touched last tells the opened page which one of them to take over.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
class CoverFlights internal constructor(
    internal val transition: SharedTransitionScope,
) {
    internal var last: Departure? = null

    /** The cover of the card that was touched last, if it's about [title]. */
    fun coverOf(title: String): Any? = last?.takeIf { it.title == title }?.cover

    /** For a card about [from] that opens the page about [to], as one on AniList can be in the library too. */
    fun redirect(from: String, to: String) {
        last = last?.let { if (it.title == from) it.copy(title = to) else it }
    }

    internal data class Departure(val key: String, val title: String, val cover: Any?)
}

/** Null where covers don't move. */
val LocalCoverFlights = staticCompositionLocalOf<CoverFlights?> { null }

private val LocalPageVisibility = compositionLocalOf<AnimatedVisibilityScope?> { null }

/** What covers of something in the library have in common. */
fun libraryCoverTitle(media: HistoryMedia, id: Long): String = "${media}_$id"

/** What covers of something on AniList have in common. */
fun aniListCoverTitle(id: Long): String = "AniList_$id"

/** How a page with a cover comes and goes, as the cover is what moves then. */
fun coverPageFade(): ContentTransform {
    return fadeIn(tween(COVER_PAGE_FADE_MILLIS)) togetherWith fadeOut(tween(COVER_PAGE_FADE_MILLIS))
}

private const val COVER_PAGE_FADE_MILLIS = 300

/** Has to be around everything between which covers move. */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun CoverFlightLayout(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    SharedTransitionLayout(modifier = modifier) {
        val flights = remember(this) { CoverFlights(this) }
        CompositionLocalProvider(LocalCoverFlights provides flights, content = content)
    }
}

/** Tells the covers of a page when it comes and goes. Only for the outer pages, as a tab isn't opened from a cover. */
@Composable
fun <T : Any> rememberCoverFlightNavEntryDecorator(): NavEntryDecorator<T> {
    return remember {
        NavEntryDecorator { entry ->
            CompositionLocalProvider(LocalPageVisibility provides LocalNavAnimatedContentScope.current) {
                entry.Content()
            }
        }
    }
}

/** For the whole card that opens the page about [title], with its [cover] for as long as that page is loading. */
@Composable
fun Modifier.coverDeparture(place: String, title: String, cover: Any?): Modifier {
    val flights = LocalCoverFlights.current ?: return this
    return pointerInput(flights, place, title, cover) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            flights.last = CoverFlights.Departure(flightKey(place, title), title, cover)
        }
    }
}

/** For the cover on that card. */
@Composable
fun Modifier.departingCover(place: String, title: String): Modifier = flyingCover(flightKey(place, title))

/** For the cover on the page about [title]. It only moves if a card with a cover was touched to get there. */
@Composable
fun Modifier.arrivingCover(title: String): Modifier {
    val flights = LocalCoverFlights.current
    // Saved, as the way back goes to the same card even if others were touched since
    val key = rememberSaveable(title) { flights?.last?.takeIf { it.title == title }?.key.orEmpty() }
    return if (key.isEmpty()) this else flyingCover(key)
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun Modifier.flyingCover(key: String): Modifier {
    val flights = LocalCoverFlights.current ?: return this
    val visibility = LocalPageVisibility.current ?: return this
    val modifier = this
    return with(flights.transition) { modifier.sharedElement(rememberSharedContentState(key), visibility) }
}

private fun flightKey(place: String, title: String) = "$place|$title"
