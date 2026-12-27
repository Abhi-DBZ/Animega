package tachiyomi.data.release

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class ReleaseNotesTest {

    private val releases = listOf("v0.21.10.0", "v0.21.9.0", "v0.21.8.0", "v0.21.7.0").map {
        GithubRelease(version = it, info = "- Notes of $it\n", releaseLink = "", assets = emptyList())
    }

    @Test
    fun `a single new version shows only its notes`() {
        releases.notesSince("0.21.9.0", limit = 4) shouldBe "- Notes of v0.21.10.0\n"
    }

    @Test
    fun `skipped versions are shown with their number`() {
        releases.notesSince("0.21.8.0", limit = 4) shouldBe
            "### 0.21.10.0\n\n- Notes of v0.21.10.0\n\n### 0.21.9.0\n\n- Notes of v0.21.9.0"
    }

    @Test
    fun `not more versions than the limit are shown`() {
        releases.notesSince("0.20.0.0", limit = 2) shouldBe releases.notesSince("0.21.8.0", limit = 4)
    }

    @Test
    fun `the newest version has nothing new`() {
        releases.notesSince("0.21.10.0", limit = 4) shouldBe ""
    }
}
