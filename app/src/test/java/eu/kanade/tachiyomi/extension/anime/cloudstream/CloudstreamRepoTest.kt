package eu.kanade.tachiyomi.extension.anime.cloudstream

import mihon.domain.extension.model.ContentWarning
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CloudstreamRepoTest {

    private val listUrl = "https://raw.githubusercontent.com/someone/extensions/refs/heads/builds/plugins.json"

    private val list = """
        [
          {
            "url": "https://example.org/Movies.cs3", "status": 1, "version": 31, "name": "Movies",
            "internalName": "MoviesProvider", "language": "hi", "tvTypes": ["Movie", "TvSeries"],
            "iconUrl": "https://example.org/icon?size=%size%", "apiVersion": 1, "fileHash": "sha256-abc"
          },
          { "url": "https://example.org/Old.cs3", "status": 0, "version": 1, "name": "Old", "internalName": "Old" },
          { "name": "No address", "internalName": "Broken" },
          {
            "url": "https://example.org/Adult.cs3", "status": 3, "version": 2, "name": "Adult",
            "internalName": "Adult Videos", "language": null, "tvTypes": ["NSFW"], "iconUrl": null
          }
        ]
    """.trimIndent()

    @Test
    fun `a bare list is a repository named after its address`() {
        val store = CloudstreamRepo.parseStore(listUrl, list)!!

        assertEquals("extensions", store.name)
        assertEquals("https://github.com/someone/extensions", store.contact.website)
        assertTrue(CloudstreamRepo.isStore(store))
        assertNull(CloudstreamRepo.parseLists(list))
    }

    @Test
    fun `a repository file names its lists`() {
        val repo = """{ "name": "Mine", "manifestVersion": 1, "pluginLists": ["$listUrl"] }"""

        assertEquals("Mine", CloudstreamRepo.parseStore("https://example.org/repo.json", repo)?.name)
        assertEquals(listOf(listUrl), CloudstreamRepo.parseLists(repo))
    }

    @Test
    fun `other files aren't repositories`() {
        listOf("[]", "{}", """[{ "pkg": "a", "name": "b" }]""", """{ "meta": {} }""", "<html>", "").forEach {
            assertNull(CloudstreamRepo.parseStore(listUrl, it), it)
        }
    }

    @Test
    fun `extensions that are down or broken are left out`() {
        val extensions = CloudstreamRepo.parseExtensions(CloudstreamRepo.parseStore(listUrl, list)!!, list)

        assertEquals(listOf("cloudstream.MoviesProvider", "cloudstream.Adult_Videos"), extensions.map { it.pkgName })
        val movies = extensions.first()
        assertTrue(movies.isCloudstream)
        assertEquals(31, movies.versionCode)
        assertEquals("hi", movies.lang)
        assertEquals(ContentWarning.SAFE, movies.contentWarning)
        assertEquals("sha256-abc", movies.fileHash)
        assertEquals("https://example.org/icon?size=128", movies.iconUrl)
        assertEquals("all", extensions.last().lang)
        assertEquals(ContentWarning.NSFW, extensions.last().contentWarning)
    }

    @Test
    fun `languages are written as in the settings`() {
        assertEquals("pt-BR", CloudstreamRepo.languageTag("pt-br"))
        assertEquals("en", CloudstreamRepo.languageTag("EN"))
        assertEquals("all", CloudstreamRepo.languageTag("none"))
        assertEquals("all", CloudstreamRepo.languageTag(""))
    }

    @Test
    fun `links of Cloudstream's own button are opened as web addresses`() {
        listOf("cloudstreamrepo://example.org/repo.json", " https://example.org/repo.json ").forEach {
            assertEquals("https://example.org/repo.json", CloudstreamRepo.toWebUrl(it))
        }
    }
}
