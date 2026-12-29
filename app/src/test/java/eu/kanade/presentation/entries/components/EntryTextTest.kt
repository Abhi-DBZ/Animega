package eu.kanade.presentation.entries.components

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class EntryTextTest {

    @Test
    fun `the score is taken out of the description`() {
        assertEquals(EntryScore("8.13", "When the moon"), entryScore("★★★★☆ 8.13\nWhen the moon"))
        assertEquals(EntryScore("8", ""), entryScore("★★★★ 8/10"))
    }

    @Test
    fun `a description without a score has none`() {
        assertNull(entryScore(null))
        assertNull(entryScore("When the moon"))
        assertNull(entryScore("★★★★☆ 8.13 is the score"))
    }

    @Test
    fun `the number is taken out of the title`() {
        assertEquals("Baseball Time", titleWithoutNumber("Episode 2: Baseball Time", 2.0))
        assertEquals("Baseball Time", titleWithoutNumber("Ch. 02 - Baseball Time", 2.0))
        assertEquals("Extra", titleWithoutNumber("Chapter 10.5: Extra", 10.5))
    }

    @Test
    fun `a title stays when the number is another one or all there is`() {
        assertEquals("Episode 3: Karma Time", titleWithoutNumber("Episode 3: Karma Time", 15.0))
        assertEquals("Episode 3", titleWithoutNumber("Episode 3", 3.0))
        assertEquals("Vol.1 Ch.3 - Karma", titleWithoutNumber("Vol.1 Ch.3 - Karma", 3.0))
    }

    @Test
    fun `a double episode keeps both numbers`() {
        assertEquals("Episode 1-2", titleWithoutNumber("Episode 1-2", 1.0))
        assertEquals("Chapter 5 - 6", titleWithoutNumber("Chapter 5 - 6", 5.0))
        assertEquals("Episode 1-2: Karma Time", titleWithoutNumber("Episode 1-2: Karma Time", 1.0))
        assertEquals("1984", titleWithoutNumber("Episode 5: 1984", 5.0))
    }

    @Test
    fun `the time left is at least a minute`() {
        assertEquals(17L, minutesLeft(position = 355_000L, duration = 1_387_000L))
        assertEquals(1L, minutesLeft(position = 1_380_000L, duration = 1_387_000L))
        assertNull(minutesLeft(position = 0L, duration = 1_387_000L))
        assertNull(minutesLeft(position = 5_000L, duration = 0L))
    }
}
