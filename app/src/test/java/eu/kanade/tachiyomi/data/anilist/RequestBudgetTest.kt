package eu.kanade.tachiyomi.data.anilist

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class RequestBudgetTest {

    private val budget = RequestBudget(windowMs = 60_000)

    @Test
    fun `takes until the limit is reached`() {
        assertEquals(0L, budget.take(cost = 10, limit = 20, now = 0))
        assertEquals(0L, budget.take(cost = 10, limit = 20, now = 1_000))
        assertEquals(58_000L, budget.take(cost = 1, limit = 20, now = 2_000))
    }

    @Test
    fun `leaves room for what has a higher limit`() {
        assertEquals(0L, budget.take(cost = 20, limit = 20, now = 0))
        assertEquals(0L, budget.take(cost = 3, limit = 28, now = 0))
    }

    @Test
    fun `gets back what is older than the window`() {
        assertEquals(0L, budget.take(cost = 20, limit = 20, now = 0))
        assertEquals(0L, budget.take(cost = 20, limit = 20, now = 60_000))
    }

    @Test
    fun `waits as long as the server asks for`() {
        budget.block(11_000)
        assertEquals(10_000L, budget.take(cost = 1, limit = 28, now = 1_000))
        assertEquals(0L, budget.take(cost = 1, limit = 28, now = 11_000))
    }
}
