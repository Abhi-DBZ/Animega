package eu.kanade.tachiyomi.ui.player.controls.components

import androidx.compose.ui.graphics.Color
import dev.vivvvek.seeker.Segment
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ChapterPartsTest {

    @Test
    fun `a video without chapters is one part`() {
        assertEquals(listOf(ChapterPart(0f, 100f, Color.Unspecified)), chapterParts(emptyList(), 100f))
    }

    @Test
    fun `each chapter ends where the next one starts`() {
        val chapters = listOf(Segment("Opening", 10f, Color.Red), Segment("Part A", 40f))

        assertEquals(
            listOf(
                ChapterPart(0f, 10f, Color.Unspecified),
                ChapterPart(10f, 40f, Color.Red),
                ChapterPart(40f, 100f, Color.Unspecified),
            ),
            chapterParts(chapters, 100f),
        )
    }

    @Test
    fun `chapters behind the end are left out`() {
        val chapters = listOf(Segment("Part A", 0f), Segment("Part B", 120f))

        assertEquals(listOf(ChapterPart(0f, 100f, Color.Unspecified)), chapterParts(chapters, 100f))
    }
}
