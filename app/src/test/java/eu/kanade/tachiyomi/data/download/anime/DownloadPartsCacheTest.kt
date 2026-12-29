package eu.kanade.tachiyomi.data.download.anime

import fi.iki.elonen.NanoHTTPD
import okhttp3.Headers
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.util.Collections

/** A download that was stopped reads the parts it already had from the device. */
class DownloadPartsCacheTest {

    @TempDir
    lateinit var dir: File

    @Test
    fun `the next attempt only downloads what is missing`() {
        val host = SegmentHost().apply { start(NanoHTTPD.SOCKET_READ_TIMEOUT, true) }
        try {
            val complete = download(host, token = "a", segments = SEGMENTS)
            dir.deleteRecursively()
            host.requested.clear()

            // Stopped after three segments, with the next ones downloaded ahead
            download(host, token = "b", segments = 3)
            val before = host.requested.toList()
            host.requested.clear()

            assertArrayEquals(complete, download(host, token = "c", segments = SEGMENTS))

            val again = host.requested.filter { it in before }
            // The first segment is never downloaded ahead
            assertTrue(again.all { it == 0 }, "downloaded again: $again")
            assertTrue(before.size >= 3)
        } finally {
            host.stop()
        }
    }

    @Test
    fun `other links to the same video have the same parts`() {
        val keys = keys("https://a.example/show/1080/", "?token=1", key = "https://a.example/key?token=1")

        assertEquals(keys, keys("https://b.example/show/1080/", "?token=2", key = "https://b.example/key?token=2"))
        assertEquals(3, keys.toSet().size)
        assertNotEquals(keys, keys("https://a.example/show/720/", "?token=1", key = "https://a.example/key?token=1"))
        assertNotEquals(keys, keys("https://a.example/show/1080/", "?token=1", key = "https://a.example/other"))
    }

    @Test
    fun `a host with the address in the query doesn't mix up videos`() {
        fun proxied(video: String) = (0..2).map { "https://proxy.example/get?url=$video-$it".toHttpUrl() }
        val playlist = "#EXTM3U\n#EXTINF:6.0,\n"

        val keys = DownloadStreamRelay.segmentPartKeys(playlist, proxied("one"))

        assertNotEquals(keys, DownloadStreamRelay.segmentPartKeys(playlist, proxied("two")))
    }

    @Test
    fun `parts are kept for queued episodes only`() {
        val cache = DownloadPartsCache(dir)
        (1L..3L).forEach { DownloadParts(File(dir, "episode_$it/video"), minFreeBytes = 0).write("0", byteArrayOf(1)) }

        cache.clean(keepEpisodeIds = setOf(1, 2))
        cache.delete(2)

        assertEquals(listOf("episode_1"), dir.list()?.toList())
    }

    @Test
    fun `nothing is kept when there is little space left`() {
        val parts = DownloadParts(dir, minFreeBytes = Long.MAX_VALUE)

        parts.write("0", byteArrayOf(1))

        assertNull(parts.read("0"))
        assertEquals(0, parts.reusedCount)
    }

    private fun keys(base: String, query: String, key: String): List<String> {
        val segments = (0..2).map { "${base}seg-$it.ts$query".toHttpUrl() }
        val text = "#EXTM3U\n#EXT-X-KEY:METHOD=AES-128,URI=\"$key\"\n" +
            segments.joinToString("\n") { "#EXTINF:6.0,\n$it" }
        return DownloadStreamRelay.segmentPartKeys(text, segments)
    }

    /** Reads the first [segments] through a new relay, as FFmpeg does. */
    private fun download(host: SegmentHost, token: String, segments: Int): ByteArray {
        val client = OkHttpClient()
        fun get(url: String) = client.newCall(Request.Builder().url(url).build()).execute().use { it.body.bytes() }

        val relay = DownloadStreamRelay(
            OkHttpClient(),
            Headers.headersOf(),
            parts = DownloadParts(File(dir, "video"), minFreeBytes = 0),
        ).open()
        relay.readAhead = true
        try {
            val playlist = get(relay.relayUrl("http://127.0.0.1:${host.listeningPort}/index.m3u8?token=$token"))
            val urls = playlist.decodeToString().lines().filter { it.startsWith("http") }
            val video = urls.take(segments).map(::get).fold(ByteArray(0)) { read, segment -> read + segment }
            // Lets the segments ahead finish, as stopping cancels them
            Thread.sleep(500)
            return video
        } finally {
            relay.stop()
        }
    }

    private class SegmentHost : NanoHTTPD("127.0.0.1", 0) {
        val requested: MutableList<Int> = Collections.synchronizedList(mutableListOf())

        override fun serve(session: IHTTPSession): Response {
            if (session.uri == "/index.m3u8") {
                val query = session.queryParameterString
                val segments = (0 until SEGMENTS).joinToString("\n") { "#EXTINF:6.0,\nseg-$it.ts?$query" }
                return newFixedLengthResponse("#EXTM3U\n$segments\n#EXT-X-ENDLIST\n")
            }
            val index = session.uri.substringAfter("seg-").substringBefore(".ts").toInt()
            requested += index
            val body = ByteArray(1_000) { (it * (index + 1)).toByte() }
            return newFixedLengthResponse(Response.Status.OK, "video/mp2t", body.inputStream(), body.size.toLong())
        }
    }

    private companion object {
        const val SEGMENTS = 12
    }
}
