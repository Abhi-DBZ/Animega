package eu.kanade.presentation.more.settings.screen.about

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class ChangelogTest {

    @Test
    fun `splits the versions`() {
        val text = "# Changelog\n\n## 2.0\n\n### New\n- One\n- Two ## three\n\n## 1.0\n- Four\n"

        parseChangelog(text) shouldBe listOf(
            ChangelogEntry(version = "2.0", notes = "### New\n- One\n- Two ## three"),
            ChangelogEntry(version = "1.0", notes = "- Four"),
        )
    }
}
