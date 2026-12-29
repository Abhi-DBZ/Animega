package eu.kanade.tachiyomi.data.download.anime

import android.text.TextUtils
import com.hippo.unifile.UniFile
import eu.kanade.tachiyomi.animesource.AnimeSource
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.items.episode.model.Episode
import tachiyomi.domain.storage.service.appStorageDirectory
import java.io.File

/** The videos of an anime are all in its folder. Earlier versions gave every episode a folder. */
class DownloadedEpisodeTest {

    @TempDir
    lateinit var root: File

    private val source = mockk<AnimeSource> { every { this@mockk.toString() } returns "Source (EN)" }
    private val anime = Anime.create().copy(id = 1, ogTitle = "Show")
    private val animeDir by lazy { File(root, "Source (EN)/Show").apply { mkdirs() } }
    private val provider by lazy {
        AnimeDownloadProvider(
            context = mockk(),
            storageManager = mockk { every { getDownloadsDirectory() } returns UniFile.fromFile(root) },
            libraryPreferences = mockk { every { disallowNonAsciiFilenames.get() } returns false },
            localFileSystem = mockk(),
            downloadPreferences = mockk { every { includeHashInDownloadFilenames.get() } returns true },
        )
    }

    @BeforeEach
    fun beforeEach() {
        // RawFile uses TextUtils.isEmpty, which is a stub in local unit tests.
        mockkStatic(TextUtils::class)
        every { TextUtils.isEmpty(any()) } answers { firstArg<CharSequence?>().isNullOrEmpty() }
    }

    @AfterEach
    fun afterEach() {
        unmockkStatic(TextUtils::class)
    }

    @Test
    fun `a finished episode is moved into the folder of the anime`() {
        write("Sub_Episode 1_abc123_tmp/Episode 1.mkv", "video")
        write("Sub_Episode 1_abc123_tmp/.nomedia", "")

        val moved = move("Sub_Episode 1_abc123_tmp", "Episode 1")

        assertEquals(listOf("Episode 1.mkv"), moved?.entries?.map { it.name })
        assertEquals(mapOf("Episode 1.mkv" to "video"), files())
    }

    @Test
    fun `the kept original comes along`() {
        write("Episode 1_tmp/Episode 1.mp4", "converted")
        write("Episode 1_tmp/Episode 1.original.mkv", "original")

        move("Episode 1_tmp", "Episode 1_abc123")

        assertEquals(
            mapOf("Episode 1_abc123.mp4" to "converted", "Episode 1_abc123.original.mkv" to "original"),
            files(),
        )
    }

    @Test
    fun `a folder with anything else in it is left alone`() {
        write("Episode 1/Episode 1.mkv", "video")
        write("Episode 1/Episode 1.ass", "subtitles")

        assertNull(move("Episode 1", "Episode 1"))

        assertEquals(2, files().size)
    }

    @Test
    fun `another video of that name is only replaced when asked to`() {
        write("Episode 1.mkv", "old")
        write("Episode 1_tmp/Episode 1.mkv", "new")

        assertNull(move("Episode 1_tmp", "Episode 1", replaces = false))
        assertEquals("old", files()["Episode 1.mkv"])

        assertNotNull(move("Episode 1_tmp", "Episode 1", replaces = true))
        assertEquals(mapOf("Episode 1.mkv" to "new"), files())
    }

    @Test
    fun `episodes are found in the folder of the anime and in one of their own`() {
        val episodes = listOf(episode(1, "Episode 1"), episode(2, "Episode 2"), episode(11, "Episode 11"))
        write("Episode 1.mkv", "one")
        write("${provider.getEpisodeDirName("Episode 2", "Sub", "/2")}/Episode 2.mkv", "two")

        val (_, found) = provider.findEpisodes(episodes, anime, source)

        assertEquals(listOf("one", "two"), found.map { it.videos.single().openInputStream().reader().readText() })
        assertNotNull(find(episodes[0]))
        assertNotNull(find(episodes[1]))
        assertNull(find(episodes[2]))
    }

    @Test
    fun `deleting an episode leaves the others`() {
        write("Episode 1.mp4", "one")
        write("Episode 1.original.mkv", "original")
        write("Episode 11.mkv", "eleven")

        assertTrue(find(episode(1, "Episode 1"))!!.delete())

        assertEquals(mapOf("Episode 11.mkv" to "eleven"), files())
    }

    @Test
    fun `episodes with the same name are told apart`() {
        val sub = episode(1, "Episode 1")
        val dub = episode(2, "episode 1")
        val names = listOf(sub, dub).map { provider.getEpisodeFileName(it, listOf(sub, dub)) }
        write("${names[0]}.mkv", "sub")

        assertNotEquals("Episode 1", names[0])
        assertNotNull(find(sub))
        assertNull(find(dub))
        assertEquals("Episode 1", provider.getEpisodeFileName(sub, listOf(sub, episode(2, "Episode 2"))))
    }

    @Test
    fun `a renamed episode keeps its hash`() {
        val old = episode(1, "Episode 1")
        val new = old.copy(name = "Pilot")
        val hashed = EpisodeFileName.withHash("Episode 1", old.url)

        assertEquals("Pilot", provider.getRenamedEpisodeFileName("Episode 1", old, new))
        assertEquals(
            EpisodeFileName.withHash("Pilot", new.url),
            provider.getRenamedEpisodeFileName(hashed, old, new),
        )
    }

    @Test
    fun `a video and its kept original are one episode`() {
        assertEquals("Episode 1.5", EpisodeFileName.ofFile("Episode 1.5.mkv"))
        assertEquals("Episode 1.5", EpisodeFileName.ofFile("Episode 1.5.original.mkv"))
        assertNull(EpisodeFileName.ofFile("Episode 1.mkv.part"))
        assertNull(EpisodeFileName.ofFile("Episode 1"))
        assertNull(EpisodeFileName.ofFile(null))
    }

    @Test
    fun `the app gets a folder of its own in the picked one`() {
        fun pick(name: String) = UniFile.fromFile(File(root, name).apply { mkdirs() })!!.appStorageDirectory()

        val created = pick("Movies")
        assertEquals("Animega", created.name)
        assertTrue(File(root, "Movies/Animega").isDirectory)
        // Picked again, or the folder itself
        assertEquals(created.filePath, pick("Movies").filePath)
        assertEquals(created.filePath, pick("Movies/Animega").filePath)

        listOf("autobackup", "downloads", "localanime").forEach { File(root, "Used/$it").mkdirs() }
        assertEquals("Used", pick("Used").name)
    }

    private fun move(folder: String, name: String, replaces: Boolean = true): DownloadedEpisode? {
        val dir = UniFile.fromFile(animeDir)!!
        return moveIntoAnimeDir(mockk(), dir.findFile(folder)!!, dir, name, replaces, mayCopy = false)
    }

    private fun find(episode: Episode) =
        provider.findEpisode(episode.name, episode.scanlator, episode.url, anime.title, source)

    private fun episode(id: Long, name: String) =
        Episode.create().copy(id = id, name = name, url = "/$id", scanlator = "Sub")

    private fun write(path: String, text: String) = File(animeDir, path).run {
        parentFile!!.mkdirs()
        writeText(text)
    }

    private fun files(): Map<String, String> = animeDir.walk().filter { it.isFile && it.name != ".nomedia" }
        .associate { it.relativeTo(animeDir).path to it.readText() }
}
