package eu.kanade.domain.history

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class ChapterPageCountsTest {

    @Test
    fun `counts are the same after storing them`() {
        val counts = mapOf(12L to 24, 7L to 180)

        parsePageCounts(formatPageCounts(counts)) shouldBe counts
    }

    @Test
    fun `only the newest counts are kept`() {
        val counts = (1L..5L).associateWith { 10 }

        parsePageCounts(formatPageCounts(counts, limit = 2)).keys shouldBe setOf(4L, 5L)
    }

    @Test
    fun `nothing or nonsense stored gives no counts`() {
        parsePageCounts("") shouldBe emptyMap()
        parsePageCounts("a:b,5,:3,9:20") shouldBe mapOf(9L to 20)
    }
}
