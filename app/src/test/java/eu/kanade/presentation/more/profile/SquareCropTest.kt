package eu.kanade.presentation.more.profile

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class SquareCropTest {

    private val crop = SquareCrop(width = 1000, height = 600)

    @Test
    fun `starts with the biggest square in the middle`() {
        crop.sidePixels shouldBe 600
        crop.left shouldBe 200
        crop.top shouldBe 0
    }

    @Test
    fun `stays inside the picture`() {
        val moved = crop.move(panX = -5f, panY = 5f, zoomChange = 2f)
        moved.sidePixels shouldBe 300
        moved.left shouldBe 700
        moved.top shouldBe 0
    }

    @Test
    fun `zooming out ends at the biggest square`() {
        val zoomedOut = crop.move(panX = 5f, panY = 0f, zoomChange = 3f).move(panX = 0f, panY = 0f, zoomChange = 0.1f)
        zoomedOut.sidePixels shouldBe 600
        zoomedOut.left shouldBe 0
    }
}
