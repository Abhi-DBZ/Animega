package eu.kanade.tachiyomi.data.track

import eu.kanade.tachiyomi.animesource.AnimeSource
import eu.kanade.tachiyomi.source.MangaSource
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CanTrackTest {

    private val animeSource = mockk<AnimeSource>()
    private val mangaSource = mockk<MangaSource>()

    @Test
    fun `an anime service doesn't track manga`() {
        val tracker = mockk<AnimeTracker>()

        assertTrue(tracker.canTrack(animeSource))
        assertFalse(tracker.canTrack(mangaSource))
    }

    @Test
    fun `a manga service doesn't track anime`() {
        val tracker = mockk<MangaTracker>()

        assertTrue(tracker.canTrack(mangaSource))
        assertFalse(tracker.canTrack(animeSource))
    }

    @Test
    fun `a server's own service only tracks what comes from it`() {
        val tracker = mockk<MangaTracker>(moreInterfaces = arrayOf(EnhancedMangaTracker::class))
        every { (tracker as EnhancedMangaTracker).accept(mangaSource) } returns false

        assertFalse(tracker.canTrack(mangaSource))
    }
}
