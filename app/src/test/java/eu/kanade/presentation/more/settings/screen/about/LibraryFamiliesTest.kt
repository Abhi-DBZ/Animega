package eu.kanade.presentation.more.settings.screen.about

import com.mikepenz.aboutlibraries.Libs
import com.mikepenz.aboutlibraries.entity.Developer
import com.mikepenz.aboutlibraries.entity.Library
import com.mikepenz.aboutlibraries.entity.License
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class LibraryFamiliesTest {

    private val apache = License(name = "Apache 2.0", url = null, hash = "apache")
    private val mit = License(name = "MIT", url = null, hash = "mit")

    private fun library(id: String, license: License = apache, author: String = "Author") = Library(
        uniqueId = id,
        artifactVersion = "1.0",
        name = id,
        description = null,
        website = null,
        developers = listOf(Developer(name = author, organisationUrl = null)),
        organization = null,
        scm = null,
        licenses = setOf(license),
    )

    private fun group(vararg libraries: Library) =
        Libs(libraries.toList(), setOf(apache, mit)).groupedByFamily().libraries

    @Test
    fun `parts of a family become one that names them all`() {
        val okHttp = group(
            library("com.squareup.okhttp3:okhttp", author = "A"),
            library("com.squareup.okhttp3:okhttp-brotli", author = "B"),
        ).single()

        assertEquals("OkHttp", okHttp.name)
        assertEquals("com.squareup.okhttp3:okhttp:1.0\ncom.squareup.okhttp3:okhttp-brotli:1.0", okHttp.description)
        assertEquals(listOf("A", "B"), okHttp.developers.map { it.name })
    }

    @Test
    fun `the closest family counts`() {
        val names = group(
            library("androidx.compose.ui:ui"),
            library("androidx.compose.ui:ui-text"),
            library("androidx.core:core"),
            library("androidx.core:core-ktx"),
        ).map { it.name }

        assertEquals(listOf("Android Jetpack", "Jetpack Compose"), names)
    }

    @Test
    fun `other licenses and libraries stay apart`() {
        val libraries = group(
            library("com.squareup.okhttp3:okhttp"),
            library("com.squareup.okhttp3:other", license = mit),
            library("org.jsoup:jsoup", license = mit),
        )
        assertEquals(3, libraries.size)
    }
}
