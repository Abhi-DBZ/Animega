package eu.kanade.tachiyomi.ui.player.utils

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

class Anime4KTest {

    @Test
    fun `every shader is part of the app`() {
        val directory = File("src/main/assets/$ANIME4K_DIR")
        Anime4KMode.entries.flatMap { it.shaders }.forEach {
            assertTrue(directory.resolve(it).isFile, it)
        }
    }

    @Test
    fun `no shader is used twice in a mode`() {
        Anime4KMode.entries.forEach { assertEquals(it.shaders.distinct(), it.shaders) }
    }
}
