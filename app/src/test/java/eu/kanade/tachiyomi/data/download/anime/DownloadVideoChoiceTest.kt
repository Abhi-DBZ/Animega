package eu.kanade.tachiyomi.data.download.anime

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DownloadVideoChoiceTest {

    @Test
    fun `is the same after it was saved`() {
        val choice = DownloadVideoChoice("HubCloud", "Hindi 1080p\n2.1 GB")

        assertEquals(choice, DownloadVideoChoice.parse(choice.serialize()))
    }

    @Test
    fun `nothing saved is no choice`() {
        assertNull(DownloadVideoChoice.parse(""))
    }

    @Test
    fun `reads the quality of a title`() {
        assertEquals(1080, DownloadVideoChoice.heightOf("Hindi 1080p [2.1 GB]"))
        assertEquals(720, DownloadVideoChoice.heightOf("Server 2 - 1280x720"))
        assertEquals(1080, DownloadVideoChoice.heightOf("1920x1080p"))
        assertEquals(1080, DownloadVideoChoice.heightOf("1080p60"))
        assertEquals(2160, DownloadVideoChoice.heightOf("Movie 4K HDR"))
        assertNull(DownloadVideoChoice.heightOf("Episode 1080"))
        assertNull(DownloadVideoChoice.heightOf("Default"))
    }

    @Test
    fun `finds the quality in an episode with another file size`() {
        val choice = DownloadVideoChoice("HubCloud", "1080p [2.1 GB]")

        assertEquals(1, choice.bestMatch(listOf("2160p [9 GB]", "1080p [1.8 GB]", "720p [900 MB]")))
    }

    @Test
    fun `keeps the language when a quality is there twice`() {
        val choice = DownloadVideoChoice("HubCloud", "Hindi 1080p [2.1 GB]")

        assertEquals(1, choice.bestMatch(listOf("English 1080p [2.3 GB]", "Hindi 1080p [1.9 GB]")))
    }

    @Test
    fun `has no match without the quality`() {
        val choice = DownloadVideoChoice("HubCloud", "1080p")

        assertEquals(-1, choice.bestMatch(listOf("720p", "480p")))
        assertEquals(-1, choice.bestMatch(emptyList()))
    }

    @Test
    fun `a title without a quality has to be the same`() {
        val choice = DownloadVideoChoice("Voe", "Default")

        assertTrue(choice.hasQuality("Default"))
        assertFalse(choice.hasQuality("Backup"))
    }
}
