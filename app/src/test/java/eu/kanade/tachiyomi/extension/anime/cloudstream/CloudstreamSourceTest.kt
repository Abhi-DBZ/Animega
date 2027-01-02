package eu.kanade.tachiyomi.extension.anime.cloudstream

import com.lagradost.cloudstream3.DubStatus
import com.lagradost.cloudstream3.HomePageResponse
import com.lagradost.cloudstream3.LoadResponse
import com.lagradost.cloudstream3.MainAPI
import com.lagradost.cloudstream3.MainPageRequest
import com.lagradost.cloudstream3.SearchResponse
import com.lagradost.cloudstream3.SubtitleFile
import com.lagradost.cloudstream3.TvType
import com.lagradost.cloudstream3.addEpisodes
import com.lagradost.cloudstream3.mainPageOf
import com.lagradost.cloudstream3.newAnimeLoadResponse
import com.lagradost.cloudstream3.newEpisode
import com.lagradost.cloudstream3.newHomePageResponse
import com.lagradost.cloudstream3.newMovieLoadResponse
import com.lagradost.cloudstream3.newMovieSearchResponse
import com.lagradost.cloudstream3.newTvSeriesLoadResponse
import com.lagradost.cloudstream3.utils.ExtractorLink
import com.lagradost.cloudstream3.utils.newExtractorLink
import eu.kanade.tachiyomi.animesource.model.AnimeFilterList
import eu.kanade.tachiyomi.animesource.model.SAnime
import eu.kanade.tachiyomi.animesource.model.SEpisode
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assertions.fail
import org.junit.jupiter.api.Test
import java.io.IOException

class CloudstreamSourceTest {

    private val site = FakeSite()
    private val source = CloudstreamSource(site, "FakePlugin", "en")

    @Test
    fun `popular titles are the first category of the home page`() = runTest {
        val page = source.getPopularAnime(1)

        assertEquals(listOf("Trending 1"), page.animes.map { it.title })
        assertEquals("https://fake.example/trending/1", page.animes.single().url)
        assertTrue(page.hasNextPage)
        assertEquals(1, source.getFilterList().size)
    }

    @Test
    fun `searching asks the site`() = runTest {
        val page = source.getSearchAnime(1, "dune", AnimeFilterList())

        assertEquals(listOf("Found dune"), page.animes.map { it.title })
    }

    @Test
    fun `a movie is one episode that plays`() = runTest {
        val episode = source.getEpisodeList(anime("https://fake.example/movie")).single()

        assertEquals("Movie", episode.name)
        val hoster = source.getHosterList(episode).single()
        assertEquals("Server", hoster.hosterName)
        assertEquals(listOf(1080, 720), hoster.videoList!!.map { it.resolution })
        val best = hoster.videoList!!.first()
        assertEquals("https://cdn.example/fresh-1/1080.m3u8", best.videoUrl)
        assertEquals("https://fake.example/", best.headers!!["Referer"])
        assertEquals(listOf("English"), best.subtitleTracks.map { it.lang })
    }

    @Test
    fun `an episode whose links are too old gets new ones`() = runTest {
        val episode = source.getEpisodeList(anime("https://fake.example/movie")).single()
        site.expired += "fresh-1"

        val video = source.getHosterList(episode).single().videoList!!.first()

        assertEquals("https://cdn.example/fresh-2/1080.m3u8", video.videoUrl)
    }

    @Test
    fun `an episode out of a backup still plays`() = runTest {
        val episode = source.getEpisodeList(anime("https://fake.example/movie")).single()
        val restored = SEpisode.create().apply {
            url = episode.url
            name = episode.name
            memo = JsonObject(emptyMap())
        }

        assertEquals(1, source.getHosterList(restored).size)
    }

    @Test
    fun `seasons are counted through and addresses stay the same`() = runTest {
        val first = source.getEpisodeList(anime("https://fake.example/series"))
        val second = source.getEpisodeList(anime("https://fake.example/series"))

        assertEquals(listOf("S2 E1 - Back", "S1 E2", "S1 E1 - Pilot"), first.map { it.name })
        assertEquals(listOf(3f, 2f, 1f), first.map { it.episode_number })
        assertEquals("https://fake.example/series#episode=s2e1", first.first().url)
        assertEquals(first.map { it.url }, second.map { it.url })
        assertEquals("https://fake.example/series", source.getEpisodeUrl(first.first()))
    }

    @Test
    fun `dubbed and subbed versions are kept apart`() = runTest {
        val episodes = source.getEpisodeList(anime("https://fake.example/anime"))

        assertEquals(setOf("Dub" to 1f, "Sub" to 1f), episodes.map { it.scanlator to it.episode_number }.toSet())
        assertEquals(2, episodes.distinctBy { it.url }.size)
    }

    @Test
    fun `what an extension is missing becomes an error the app can show`() = runTest {
        try {
            source.getEpisodeList(anime("https://fake.example/broken"))
            fail<Unit>("It has to fail")
        } catch (e: IOException) {
            assertTrue("doesn't have" in e.message!!)
        }
    }

    private fun anime(address: String) = SAnime.create().apply {
        url = address
        title = "Title"
    }

    private class FakeSite : MainAPI() {
        override var name = "Fake"
        override var mainUrl = "https://fake.example"
        override val hasMainPage = true
        override val mainPage = mainPageOf("trending" to "Trending", "new" to "New")

        val expired = mutableSetOf<String>()
        private var visits = 0

        override suspend fun getMainPage(page: Int, request: MainPageRequest): HomePageResponse =
            newHomePageResponse(
                request.name,
                listOf(newMovieSearchResponse("${request.name} $page", "/${request.data}/$page")),
                hasNext = true,
            )

        override suspend fun search(query: String): List<SearchResponse> =
            listOf(newMovieSearchResponse("Found $query", "/movie"))

        override suspend fun load(url: String): LoadResponse {
            visits++
            return when (url.substringAfterLast('/')) {
                "movie" -> newMovieLoadResponse("A movie", url, TvType.Movie, "fresh-$visits")

                "series" -> newTvSeriesLoadResponse(
                    "A series",
                    url,
                    TvType.TvSeries,
                    listOf(
                        newEpisode("/a?token=$visits") {
                            season = 1
                            episode = 1
                            name = "Pilot"
                        },
                        newEpisode("/b?token=$visits") {
                            season = 1
                            episode = 2
                        },
                        newEpisode("/c?token=$visits") {
                            season = 2
                            episode = 1
                            name = "Back"
                        },
                    ),
                )

                "anime" -> newAnimeLoadResponse("An anime", url, TvType.Anime) {
                    addEpisodes(DubStatus.Subbed, listOf(newEpisode("/sub") { episode = 1 }))
                    addEpisodes(DubStatus.Dubbed, listOf(newEpisode("/dub") { episode = 1 }))
                }

                else -> throw NoClassDefFoundError("com/lagradost/cloudstream3/Missing")
            }
        }

        override suspend fun loadLinks(
            data: String,
            isCasting: Boolean,
            subtitleCallback: (SubtitleFile) -> Unit,
            callback: (ExtractorLink) -> Unit,
        ): Boolean {
            val key = data.substringAfterLast('/')
            if (key in expired) return false
            @Suppress("DEPRECATION")
            subtitleCallback(SubtitleFile("English", "https://cdn.example/en.srt"))
            listOf(720, 1080).forEach { height ->
                callback(
                    newExtractorLink("Server", "Server", "https://cdn.example/$key/$height.m3u8") {
                        referer = "https://fake.example/"
                        quality = height
                    },
                )
            }
            return true
        }
    }
}
