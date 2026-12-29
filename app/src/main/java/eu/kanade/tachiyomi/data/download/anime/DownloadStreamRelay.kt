package eu.kanade.tachiyomi.data.download.anime

import eu.kanade.tachiyomi.util.lang.Hash.md5
import fi.iki.elonen.NanoHTTPD
import logcat.LogPriority
import okhttp3.Call
import okhttp3.Callback
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.Dns
import okhttp3.Headers
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import tachiyomi.core.common.util.system.logcat
import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream
import java.net.InetAddress
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ExecutionException
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

/**
 * Serves a download's network inputs to FFmpeg from 127.0.0.1, fetching them with OkHttp.
 *
 * FFmpeg's HLS demuxer doesn't reconnect segment requests (it doesn't pass `reconnect` on to them),
 * so a connection that drops or stalls in the middle of a segment loses the rest of that segment and
 * the downloaded episode skips. The relay resumes a cut response with a Range request from where it
 * stopped, so FFmpeg only ever reads complete responses. HLS playlists are rewritten so that their
 * segments, keys, init sections and renditions are fetched through the relay too.
 *
 * A host that only trickles never runs into the read timeout, but holds up everything after it. So a
 * connection that stays slow for [slowAfterMillis] is replaced by a new one from where it is.
 *
 * With [readAhead] on, the relay also downloads ahead in parallel: the next HLS segments
 * ([HlsSegmentReadAhead]) and the next byte ranges of a plain video file ([ParallelRangeStream]).
 *
 * What is downloaded ahead is also kept in [parts], if there are any, and read from there by the next
 * attempt at the same video.
 *
 * When a response can't be completed or the host refuses it, [failure] is set and FFmpeg sees an
 * error. The download has to fail then, since FFmpeg would otherwise skip the segment and still
 * write the file.
 */
class DownloadStreamRelay(
    client: OkHttpClient,
    headers: Headers,
    private val slowAfterMillis: Long = SLOW_AFTER_MILLIS,
    private val parts: DownloadParts? = null,
) : NanoHTTPD(LOOPBACK, 0) {

    // Sources often copy browser headers. OkHttp only decompresses responses itself when the request
    // has no Accept-Encoding, a fixed Host breaks segments served from another domain, and the relay
    // sets Range itself.
    private val headers = headers.newBuilder()
        .removeAll("Accept-Encoding")
        .removeAll("Host")
        .removeAll("Range")
        .build()

    private val client = client.newBuilder()
        .connectTimeout(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .callTimeout(0, TimeUnit.SECONDS)
        .cache(null)
        .build()

    // Videos an extension serves from the device itself (a local HLS proxy). A DNS-over-HTTPS
    // client won't look up "localhost", and such a server often fetches and decrypts a whole
    // segment before it answers, so it gets no read timeout: the download's stall timeout still
    // stops a server that hangs.
    private val loopbackClient = this.client.newBuilder()
        .dns(LOOPBACK_DNS)
        .readTimeout(0, TimeUnit.SECONDS)
        .build()

    // HTTP/2 would send every range and segment over one connection. Slow hosts limit each connection,
    // and on a mobile network one that slows down would take all of them with it.
    private val rangeClient = this.client.newBuilder()
        .protocols(listOf(Protocol.HTTP_1_1))
        // Its own, so that connections which died with the network can be dropped, and requests with a time
        // limit don't wait for those of the source
        .connectionPool(ConnectionPool())
        .dispatcher(Dispatcher().apply { maxRequestsPerHost = READ_AHEAD_THREADS })
        .build()

    private val connectionsByHost = ConcurrentHashMap<String, HostConnections>()

    // Named once each in the log, which tells what a slow download was read from
    private val knownHosts = ConcurrentHashMap<String, Unit>()

    private val hostsRefusingOwnConnections = ConcurrentHashMap<String, Unit>()

    private val readAheadExecutor: ExecutorService = Executors.newFixedThreadPool(READ_AHEAD_THREADS) { task ->
        Thread(task, "DownloadReadAhead").apply { isDaemon = true }
    }
    private val partKeys = ConcurrentHashMap<HttpUrl, String>()
    private val segmentReadAhead = HlsSegmentReadAhead(readAheadExecutor, SEGMENTS_AHEAD, ::fetchWhole)

    /**
     * Whether responses are downloaded ahead in parallel. Off while the source is probed: ffprobe
     * opens every variant of a master playlist, most of which aren't downloaded.
     */
    @Volatile
    var readAhead = false

    private val nextId = AtomicInteger()
    private val urlById = ConcurrentHashMap<String, HttpUrl>()
    private val idByUrl = ConcurrentHashMap<HttpUrl, String>()

    private val _failure = AtomicReference<StreamRelayException?>()

    /** The first response the relay gave up on, if any. */
    val failure: StreamRelayException? get() = _failure.get()

    /** Called on the first response the relay gives up on, e.g. to stop FFmpeg right away. */
    @Volatile
    var onFailure: ((StreamRelayException) -> Unit)? = null

    /**
     * Forgets earlier failures. ffprobe opens the variants of a master playlist that FFmpeg may not
     * download, so a failure while probing must not fail the download.
     */
    fun clearFailure() {
        _failure.set(null)
    }

    fun open(): DownloadStreamRelay = apply { start(SOCKET_READ_TIMEOUT, true) }

    override fun stop() {
        segmentReadAhead.clear()
        readAheadExecutor.shutdownNow()
        rangeClient.dispatcher.executorService.shutdown()
        rangeClient.connectionPool.evictAll()
        super.stop()
    }

    /** Returns the relay URL FFmpeg should read [url] from, or [url] itself if it isn't fetched over the network. */
    fun relayUrl(url: String): String {
        return url.toHttpUrlOrNull()?.let(::relayUrl) ?: url
    }

    private fun relayUrl(url: HttpUrl): String {
        val id = idByUrl.getOrPut(url) {
            nextId.incrementAndGet().toString().also { urlById[it] = url }
        }
        // Keep the last path segment: FFmpeg picks demuxers and checks segment extensions by name.
        val name = url.pathSegments.lastOrNull { it.isNotEmpty() } ?: "stream"
        return HttpUrl.Builder()
            .scheme("http")
            .host(LOOPBACK)
            .port(listeningPort)
            .addPathSegment(id)
            .addPathSegment(name)
            .build()
            .toString()
    }

    override fun serve(session: IHTTPSession): Response {
        val id = session.uri.trimStart('/').substringBefore('/')
        val url = urlById[id] ?: return newFixedLengthResponse(Response.Status.NOT_FOUND, MIME_PLAINTEXT, "")
        return try {
            relay(url, session.headers["range"])
        } catch (e: IOException) {
            fail(url, e)
            newFixedLengthResponse(status(502, "Bad Gateway"), MIME_PLAINTEXT, "")
        }
    }

    private fun relay(url: HttpUrl, range: String?): Response {
        // FFmpeg asks for "bytes=0-" even when it reads a whole response
        if (readAhead && (range == null || range == "bytes=0-")) {
            // The first segment isn't downloaded ahead, but it is kept when an earlier attempt got past it
            (segmentReadAhead.take(url) ?: keptPart(url))?.let { segment ->
                return newFixedLengthResponse(
                    Response.Status.OK,
                    "application/octet-stream",
                    ByteArrayInputStream(segment),
                    segment.size.toLong(),
                )
            }
        }

        val upstream = if (segmentReadAhead.isSegment(url)) fetchSegment(url, range) else fetch(url, range)
        val code = upstream.code
        if (code != 200 && code != 206) {
            upstream.close()
            // FFmpeg skips an HLS segment it can't fetch and still writes the file. 416 is a range
            // past the end, which FFmpeg asks for when it reads to the end of a file.
            if (code != 416) fail(url, IOException("HTTP $code"))
            return newFixedLengthResponse(status(code, upstream.message), MIME_PLAINTEXT, "")
        }

        if (isPlaylist(upstream)) {
            val text = upstream.use { it.body.string() }
            // Byte-range segments are read with Range requests, which aren't downloaded ahead
            if ("#EXTINF" in text && "#EXT-X-BYTERANGE" !in text) {
                val segments = mediaSegments(text, upstream.request.url)
                if (parts != null) partKeys.putAll(segments.zip(segmentPartKeys(text, segments)))
                segmentReadAhead.addPlaylist(segments)
            }
            val rewritten = rewritePlaylist(text, upstream.request.url) { relayUrl(it) }
            return newFixedLengthResponse(Response.Status.OK, HLS_MIME, rewritten)
        }

        val length = upstream.body.contentLength()
        val downloadsAhead = readAhead && length >= MIN_PARALLEL_BYTES && url.host !in LOOPBACK_HOSTS
        val body = if (downloadsAhead && (code == 206 || servesRanges(url, upstream))) {
            val start = startOffset(upstream, range)
            upstream.close()
            val connections = connectionsByHost.computeIfAbsent(url.host) { HostConnections(PARALLEL_RANGES) }
            ParallelRangeStream(start, start + length, RANGE_CHUNK_BYTES, connections::limit, readAheadExecutor) {
                    from,
                    to,
                ->
                keepPart("${url.encodedPath} ${start + length} $from-$to") { fetchRange(url, from, to, connections) }
            }
        } else {
            ResumingInputStream(url, upstream, range)
        }
        val response = if (length >= 0) {
            newFixedLengthResponse(status(code, upstream.message), upstream.mime(), body, length)
        } else {
            newChunkedResponse(status(code, upstream.message), upstream.mime(), body)
        }
        upstream.header("Content-Range")?.let { response.addHeader("Content-Range", it) }
        upstream.header("Accept-Ranges")?.let { response.addHeader("Accept-Ranges", it) }
        return response
    }

    private fun request(url: HttpUrl, range: String?): Request = Request.Builder()
        .url(url)
        .headers(headers)
        .apply { range?.let { header("Range", it) } }
        .build()

    /**
     * Requests [url], retrying network errors and server errors.
     *
     * @param waitsWhenLimited also retries when the host answers that there were too many requests.
     */
    private fun fetch(
        url: HttpUrl,
        range: String?,
        client: OkHttpClient = clientFor(url),
        waitsWhenLimited: Boolean = true,
    ): okhttp3.Response {
        val request = request(url, range)
        if (knownHosts.putIfAbsent(url.host, Unit) == null) {
            logcat(LogPriority.INFO) { "Download relay reads from ${url.host}" }
        }
        var lastError: IOException? = null
        repeat(MAX_ATTEMPTS) { attempt ->
            if (attempt > 0) {
                logcat(LogPriority.INFO) { "Download relay asks ${url.host} again (${lastError?.message})" }
                Thread.sleep(retryDelayMillis(attempt))
            }
            try {
                val startedAt = System.nanoTime()
                val response = client.newCall(request).execute()
                val millis = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt)
                if (millis >= LOGGED_WAIT_MILLIS) {
                    logcat(LogPriority.INFO) { "Download relay waited $millis ms for ${url.host} to answer" }
                }
                val mayRecover = response.code >= 500 || (waitsWhenLimited && response.code == TOO_MANY_REQUESTS)
                if (!mayRecover || attempt == MAX_ATTEMPTS - 1) return response
                response.close()
                lastError = IOException("HTTP ${response.code}")
            } catch (e: IOException) {
                lastError = e
            }
        }
        throw lastError!!
    }

    /** Requests a segment over a connection of its own, or like anything else from a host that refuses that. */
    private fun fetchSegment(url: HttpUrl, range: String?): okhttp3.Response {
        if (url.host in LOOPBACK_HOSTS || hostsRefusingOwnConnections.containsKey(url.host)) return fetch(url, range)
        val response = fetch(url, range, rangeClient)
        if (response.code !in REFUSED_CODES) return response
        response.close()
        val shared = fetch(url, range)
        if (shared.code !in REFUSED_CODES) {
            logcat(LogPriority.INFO) { "Download relay shares a connection to ${url.host} (HTTP ${response.code})" }
            hostsRefusingOwnConnections[url.host] = Unit
        }
        return shared
    }

    /** Downloads a whole HLS segment ahead. A failure isn't reported: FFmpeg's own request retries it. */
    private fun fetchWhole(url: HttpUrl): ByteArray {
        val key = partKeys[url] ?: return fetchSegmentWhole(url)
        return keepPart(key) { fetchSegmentWhole(url) }
    }

    private fun keptPart(url: HttpUrl): ByteArray? = partKeys[url]?.let { parts?.read(it) }

    /** Returns the part an earlier attempt kept, or what [fetch] gets, which is then kept. */
    private inline fun keepPart(key: String, fetch: () -> ByteArray): ByteArray {
        if (parts == null) return fetch()
        return parts.read(key) ?: fetch().also { parts.write(key, it) }
    }

    private fun fetchSegmentWhole(url: HttpUrl): ByteArray {
        val response = fetchSegment(url, null)
        if (response.code != 200 && response.code != 206) {
            response.close()
            throw IOException("HTTP ${response.code}")
        }
        return ResumingInputStream(url, response, null, reportsFailure = false).use { it.readBytes() }
    }

    /** Fetches a range, opening fewer connections from then on when the host refuses that many. */
    private fun fetchRange(url: HttpUrl, from: Long, to: Long, connections: HostConnections): ByteArray {
        for (attempt in 1 until MAX_ATTEMPTS) {
            connections.withConnection { fetchRange(url, from, to, isLastAttempt = false) }?.let { return it }
            connections.reduceTo(CAUTIOUS_PARALLEL_RANGES)
            Thread.sleep(retryDelayMillis(attempt))
        }
        return connections.withConnection { fetchRange(url, from, to, isLastAttempt = true) }!!
    }

    /** Null when the host refuses one more connection, unless it [isLastAttempt], which fails. */
    private fun fetchRange(url: HttpUrl, from: Long, to: Long, isLastAttempt: Boolean): ByteArray? {
        val range = "bytes=$from-$to"
        val response = fetch(url, range, rangeClient, waitsWhenLimited = false)
        if (response.code in TOO_MANY_CONNECTIONS_CODES && !isLastAttempt) {
            response.close()
            return null
        }
        val start = response.header("Content-Range")?.let(::contentRangeStart)
        if (response.code != 206 || start != from) {
            response.close()
            val error = IOException("Host didn't send $range (HTTP ${response.code}, starts at $start)")
            fail(url, error)
            throw error
        }
        val bytes = ResumingInputStream(url, response, range).use { it.readBytes() }
        if (bytes.size.toLong() != to - from + 1) {
            val error = IOException("Host sent ${bytes.size} bytes of $range")
            fail(url, error)
            throw error
        }
        return bytes
    }

    /** OK.ru answers 200 to a range that covers the whole file, so [response] alone doesn't tell. */
    private fun servesRanges(url: HttpUrl, response: okhttp3.Response): Boolean =
        response.header("Accept-Ranges") == "bytes" && fetch(url, "bytes=0-0").use { it.code == 206 }

    internal fun clientFor(url: HttpUrl): OkHttpClient = if (url.host in LOOPBACK_HOSTS) loopbackClient else client

    private fun fail(url: HttpUrl, e: IOException) {
        val failure = StreamRelayException("Couldn't fetch ${url.redacted()}: ${e.message}", e)
        if (_failure.compareAndSet(null, failure)) {
            logcat(LogPriority.WARN, e) { "Download relay gave up on ${url.redacted()}" }
            onFailure?.invoke(failure)
        }
    }

    /**
     * The body of a media response. When the connection fails before the body is complete, the rest
     * is requested with a Range request from the first missing byte, so the reader never sees the gap.
     */
    private inner class ResumingInputStream(
        private val url: HttpUrl,
        first: okhttp3.Response,
        requestedRange: String?,
        private val reportsFailure: Boolean = true,
    ) : InputStream() {

        private var current: okhttp3.Response = first
        private var input: InputStream = first.body.byteStream()

        // Absolute offsets in the resource of the next byte to read and of the end (exclusive),
        // when known.
        private var position: Long = startOffset(first, requestedRange)
        private var end: Long? = endOffset(first, position)

        // OkHttp decompresses it, so the position isn't one in what the host would send
        private val isCompressed = first.networkResponse?.header("Content-Encoding") != null

        private var resumes = 0

        // Reading since the speed was last looked at. Time the reader takes itself doesn't count.
        private var readNanos = 0L
        private var readBytes = 0L
        private var replacements = 0

        private val firstPosition = position
        private var totalNanos = 0L

        override fun read(): Int {
            val buffer = ByteArray(1)
            return if (read(buffer, 0, 1) == -1) -1 else buffer[0].toInt() and 0xff
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            while (true) {
                val error = try {
                    val startedAt = System.nanoTime()
                    val n = input.read(b, off, len)
                    val nanos = System.nanoTime() - startedAt
                    totalNanos += nanos
                    if (n > 0) {
                        position += n
                        if (isCrawling(n, nanos)) replaceConnection()
                        return n
                    }
                    val knownEnd = end
                    if (knownEnd == null || position >= knownEnd) return -1
                    IOException("Stream ended at $position of $knownEnd")
                } catch (e: IOException) {
                    e
                }
                resume(error)
            }
        }

        private fun isCrawling(bytes: Int, nanos: Long): Boolean {
            if (isCompressed || replacements >= MAX_REPLACEMENTS || url.host in LOOPBACK_HOSTS) return false
            if (end?.let { position >= it } == true) return false
            readBytes += bytes
            readNanos += nanos
            val millis = TimeUnit.NANOSECONDS.toMillis(readNanos)
            if (millis < slowAfterMillis) return false
            val isSlow = readBytes * 1000 / millis < SLOW_BYTES_PER_SECOND
            readBytes = 0
            readNanos = 0
            return isSlow
        }

        /** Goes on over a new connection, or over the slow one if the host doesn't give a new one. */
        private fun replaceConnection() {
            replacements++
            val response = try {
                // Over HTTP/2 it would be the same connection again
                // The slow one isn't read meanwhile, so it has to be soon
                rangeClient.newCall(request(url, missingRange())).executeWithin(REPLACEMENT_TIMEOUT_MILLIS)
            } catch (e: IOException) {
                logcat(LogPriority.INFO) { "Download relay keeps slow ${url.redacted()} (${e.message})" }
                return
            }
            if (response.code != 206 || response.header("Content-Range")?.let(::contentRangeStart) != position) {
                logcat(LogPriority.INFO) { "Download relay keeps slow ${url.redacted()} (HTTP ${response.code})" }
                response.close()
                replacements = MAX_REPLACEMENTS
                return
            }
            logcat(LogPriority.INFO) { "Download relay replaced slow ${url.redacted()} at $position of $end" }
            current.close()
            current = response
            input = response.body.byteStream()
            end = end ?: endOffset(response, position)
        }

        private fun missingRange() = "bytes=$position-${end?.minus(1) ?: ""}"

        private fun resume(cause: IOException) {
            current.close()
            // Interrupted when the relay stops, e.g. a cancelled read ahead: nothing to resume
            if (Thread.currentThread().isInterrupted) throw cause
            if (end == null || resumes >= MAX_RESUMES) {
                if (reportsFailure) fail(url, cause)
                throw cause
            }
            resumes++
            logcat(LogPriority.INFO) {
                "Download relay resuming ${url.redacted()} at $position of $end (${cause.message})"
            }
            // After the network changed, the other idle connections are dead too
            rangeClient.connectionPool.evictAll()
            Thread.sleep(retryDelayMillis(resumes))
            val response = try {
                fetchSegment(url, missingRange())
            } catch (e: IOException) {
                resume(e)
                return
            }
            val start = response.header("Content-Range")?.let(::contentRangeStart)
            if (response.code != 206 || start != position) {
                response.close()
                val error = IOException("Host didn't resume at $position (HTTP ${response.code}, starts at $start)")
                if (reportsFailure) fail(url, error)
                throw error
            }
            current = response
            input = response.body.byteStream()
        }

        override fun close() {
            val millis = TimeUnit.NANOSECONDS.toMillis(totalNanos)
            if (millis >= LOGGED_WAIT_MILLIS) {
                val kib = (position - firstPosition) / 1024
                logcat(LogPriority.INFO) { "Download relay got $kib KiB from ${url.host} in $millis ms" }
            }
            current.close()
        }
    }

    companion object {
        private const val LOOPBACK = "127.0.0.1"
        private const val HLS_MIME = "application/vnd.apple.mpegurl"
        private val LOOPBACK_HOSTS = setOf(LOOPBACK, "localhost", "[::1]", "::1")

        internal val LOOPBACK_DNS = Dns { host ->
            if (host.equals("localhost", ignoreCase = true)) {
                listOf(InetAddress.getByAddress("localhost", byteArrayOf(127, 0, 0, 1)))
            } else {
                Dns.SYSTEM.lookup(host)
            }
        }

        // For each address of the host: with four of them, 15 seconds added up to a minute without a network
        private const val CONNECT_TIMEOUT_SECONDS = 8L

        // A host that sends nothing for this long is treated as a dropped connection and resumed.
        private const val READ_TIMEOUT_SECONDS = 20L

        // Waiting this long for a host is worth a line in the log
        private const val LOGGED_WAIT_MILLIS = 5_000L

        // For each of the parts read at the same time. On a slow network all are slow, so only a few are replaced.
        private const val SLOW_AFTER_MILLIS = 3_000L
        private const val SLOW_BYTES_PER_SECOND = 256L * 1024
        private const val MAX_REPLACEMENTS = 2
        private const val REPLACEMENT_TIMEOUT_MILLIS = 6_000L

        // FFmpeg may pause reading while it writes; the relay waits as long as the download's
        // stall timeout instead of closing the connection on it.
        private const val SOCKET_READ_TIMEOUT = 3 * 60 * 1000

        // An HLS video can come with a dozen audio and subtitle playlists, all read ahead at the same time
        private const val READ_AHEAD_THREADS = 16
        private const val SEGMENTS_AHEAD = 4
        private const val PARALLEL_RANGES = 16
        private const val CAUTIOUS_PARALLEL_RANGES = 4
        private const val RANGE_CHUNK_BYTES = 1024L * 1024
        private const val TOO_MANY_REQUESTS = 429
        private val REFUSED_CODES = setOf(400, 403, 421, 505)
        private val TOO_MANY_CONNECTIONS_CODES = setOf(403, TOO_MANY_REQUESTS)

        // Smaller responses, such as the index at the end of an MP4, aren't worth splitting
        private const val MIN_PARALLEL_BYTES = 8 * RANGE_CHUNK_BYTES

        private const val MAX_ATTEMPTS = 4
        private const val MAX_RESUMES = 8

        private fun retryDelayMillis(attempt: Int) = 1000L shl (attempt - 1).coerceAtMost(4)

        // From the host to the path, and from the query on
        private val URI_QUERY = Regex("""(?<=URI=")https?://[^/"]*|\?[^"]*(?=")""")

        private val URI_ATTRIBUTE = Regex("""URI="([^"]*)"""")

        private fun isPlaylist(response: okhttp3.Response): Boolean {
            val head = response.peekBody(PLAYLIST_PEEK_BYTES).string().removePrefix("\uFEFF").trimStart()
            return head.startsWith("#EXTM3U")
        }

        private const val PLAYLIST_PEEK_BYTES = 64L

        /**
         * Rewrites every URI in the HLS playlist [text] (segments, variant playlists, and the `URI`
         * attributes of tags such as `#EXT-X-KEY`, `#EXT-X-MAP` and `#EXT-X-MEDIA`) to [relay] of the
         * URI resolved against [base]. URIs that aren't http(s), such as `data:` keys, are kept.
         */
        internal fun rewritePlaylist(text: String, base: HttpUrl, relay: (HttpUrl) -> String): String {
            fun rewrite(uri: String): String = base.resolve(uri)?.let(relay) ?: uri
            return text.lineSequence().joinToString("\n") { line ->
                val trimmed = line.trim()
                when {
                    trimmed.isEmpty() -> line
                    trimmed.startsWith("#") -> URI_ATTRIBUTE.replace(line) { "URI=\"${rewrite(it.groupValues[1])}\"" }
                    else -> rewrite(trimmed)
                }
            }
        }

        /** The segment URIs of the media playlist [text], resolved against [base]. */
        internal fun mediaSegments(text: String, base: HttpUrl): List<HttpUrl> = text.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .mapNotNull { base.resolve(it) }
            .toList()

        /**
         * Names for the [segments] of the media playlist [text] that stay the same when the host gives out
         * new links to the same video, from another server or with another token, but not when it's
         * another video or encrypted another way.
         */
        internal fun segmentPartKeys(text: String, segments: List<HttpUrl>): List<String> {
            val paths = segments.map { it.encodedPath }
            // Some hosts have the whole address in the query, with the same path for everything
            val names = if (paths.toSet().size == paths.size) paths else segments.map { it.toString() }
            val tags = text.lineSequence()
                .map { it.trim() }
                .filter { it.startsWith("#EXTINF") || it.startsWith("#EXT-X-KEY") || it.startsWith("#EXT-X-MAP") }
                .map { it.replace(URI_QUERY, "") }
            val video = md5((tags + names).joinToString("\n"))
            return segments.indices.map { "$video $it" }
        }

        internal fun contentRangeStart(contentRange: String): Long? =
            contentRange.substringAfter("bytes ", "").substringBefore('-').trim().toLongOrNull()

        private fun startOffset(response: okhttp3.Response, requestedRange: String?): Long {
            if (response.code != 206) return 0
            return response.header("Content-Range")?.let(::contentRangeStart)
                ?: requestedRange?.substringAfter("bytes=")?.substringBefore('-')?.toLongOrNull()
                ?: 0
        }

        private fun endOffset(response: okhttp3.Response, start: Long): Long? {
            val length = response.body.contentLength()
            // Without a length, a cut can't be told apart from the end, so it can't be resumed.
            // A host that doesn't support ranges fails the resume, which is checked.
            return if (length < 0) null else start + length
        }

        private fun okhttp3.Response.mime() = header("Content-Type") ?: "application/octet-stream"

        private fun status(code: Int, message: String) = object : Response.IStatus {
            override fun getDescription() = "$code $message"
            override fun getRequestStatus() = code
        }

        private fun HttpUrl.redacted() = newBuilder().query(null).build().toString()
    }
}

/** Executes the call, but gives up on it when there is no answer after [millis]. Its body has no limit. */
private fun Call.executeWithin(millis: Long): Response {
    val answer = CompletableFuture<Response>()
    enqueue(
        object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                answer.completeExceptionally(e)
            }

            override fun onResponse(call: Call, response: Response) {
                if (!answer.complete(response)) response.close()
            }
        },
    )
    fun giveUp() {
        // It may have come at the last moment
        if (!answer.cancel(false)) runCatching { answer.get().close() }
        cancel()
    }
    return try {
        answer.get(millis, TimeUnit.MILLISECONDS)
    } catch (e: ExecutionException) {
        throw e.cause as? IOException ?: IOException(e.cause)
    } catch (e: TimeoutException) {
        giveUp()
        throw IOException("no answer in $millis ms")
    } catch (e: InterruptedException) {
        giveUp()
        Thread.currentThread().interrupt()
        throw IOException("interrupted")
    }
}

/** The relay couldn't fetch one of a video's responses from its host. */
class StreamRelayException(message: String, cause: Throwable) : IOException(message, cause)
