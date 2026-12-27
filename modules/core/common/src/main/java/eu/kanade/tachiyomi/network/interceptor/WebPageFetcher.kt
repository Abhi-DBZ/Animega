package eu.kanade.tachiyomi.network.interceptor

import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import logcat.LogPriority
import okhttp3.Headers
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import tachiyomi.core.common.util.system.logcat
import java.io.ByteArrayInputStream
import java.io.IOException
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.Semaphore
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * Sends requests from within the web page of their site, the same one the user sees on opening it. Some sites accept a
 * passed Cloudflare check only from the browser it was passed in, and some networks cut the app's own connections to a
 * site but not those of a browser.
 *
 * The page of a site stays open for a while, as a list is followed by all of its covers.
 */
internal class WebPageFetcher(
    private val createWebView: (Request) -> WebView,
) {

    sealed interface Result {
        class Answer(val response: Response) : Result

        /** The page asks for a check that it can't pass by itself. */
        data object CheckNeeded : Result

        /** The page doesn't open. */
        data object Unreachable : Result
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private val slots = Semaphore(MAX_REQUESTS)
    private val pages = mutableMapOf<PageKey, Page>()

    /**
     * Must not be called on the main thread.
     *
     * @param isCanceled whether nobody waits for the answer any more.
     */
    fun fetch(request: Request, isCanceled: () -> Boolean): Result {
        val deadline = TimeSource.Monotonic.markNow() + TIMEOUT
        while (!slots.tryAcquire(POLL.inWholeMilliseconds, TimeUnit.MILLISECONDS)) {
            if (isCanceled()) throw IOException("Canceled")
            if (deadline.hasPassedNow()) return Result.Unreachable
        }
        return try {
            val key = PageKey(request.url.origin(), request.header("User-Agent"))
            val page = synchronized(pages) { pages.getOrPut(key) { Page(key, request) }.also { it.uses++ } }
            try {
                page.fetch(request, deadline, isCanceled)
                    // The next try starts anew, as the user may have passed the check meanwhile
                    .also { if (it !is Result.Answer) page.forget() }
            } finally {
                page.closeWhenIdle()
            }
        } finally {
            slots.release()
        }
    }

    private fun Page.fetch(request: Request, deadline: TimeMark, isCanceled: () -> Boolean): Result {
        val script = fetchScript(nextId.incrementAndGet(), request)
        var checkStart: TimeMark? = null
        var refusals = 0
        while (!deadline.hasPassedNow()) {
            if (isCanceled()) throw IOException("Canceled")
            when (val answer = run(script)) {
                null -> Unit

                UNREACHABLE -> return Result.Unreachable

                // Only this request, the page itself is there
                FAILED -> throw IOException("The web page couldn't load ${request.url}")

                CHECK -> {
                    val start = checkStart ?: TimeSource.Monotonic.markNow().also { checkStart = it }
                    if (start.elapsedNow() > CHECK_TIMEOUT) return Result.CheckNeeded
                }

                else -> {
                    val response = readAnswer(request, answer) ?: throw IOException("Unreadable answer")
                    if (!response.isCloudflareChallenge()) return Result.Answer(response)
                    // Only this address is checked, so the check has to be passed there
                    if (request.method != "GET" || ++refusals > 1) return Result.CheckNeeded
                    open(request.url)
                }
            }
            Thread.sleep(POLL.inWholeMilliseconds)
        }
        return if (checkStart != null) Result.CheckNeeded else Result.Unreachable
    }

    private data class PageKey(val origin: String, val userAgent: String?)

    private inner class Page(private val key: PageKey, request: Request) {

        /** How often it was asked for, to notice that it was used again. Guarded by [pages]. */
        var uses = 0

        // Only used on the main thread
        private var webView: WebView? = null
        private var address = request.url.newBuilder().encodedPath("/").query(null).fragment(null).build()
        private var isFailed = false
        private var isLost = false
        private var failures = 0

        init {
            mainHandler.post {
                webView = createWebView(request).apply {
                    // The page itself is never seen
                    settings.blockNetworkImage = true
                    webViewClient = Client()
                    loadUrl(address.toString())
                }
            }
        }

        fun open(url: HttpUrl) {
            mainHandler.post {
                if (address == url) return@post
                address = url
                webView?.loadUrl(url.toString())
            }
        }

        /** Runs [script] on the page as it is now. Null if there's nothing yet, like while the page still opens. */
        fun run(script: String): String? {
            val answers = ArrayBlockingQueue<String>(1)
            mainHandler.post {
                val view = webView
                when {
                    isLost || view == null -> answers.offer(Json.encodeToString(UNREACHABLE))

                    isFailed && ++failures > MAX_FAILURES -> answers.offer(Json.encodeToString(UNREACHABLE))

                    isFailed -> {
                        // A connection that was cut often works the next time
                        isFailed = false
                        view.loadUrl(address.toString())
                        answers.offer("null")
                    }

                    else -> view.evaluateJavascript(script) { answers.offer(it ?: "null") }
                }
            }
            val answer = answers.poll(SCRIPT_TIMEOUT.inWholeMilliseconds, TimeUnit.MILLISECONDS) ?: return null
            return Json.decodeFromString<String?>(answer)
        }

        /** The requests that are still running on it can end. */
        fun forget() {
            synchronized(pages) { pages.remove(key, this) }
        }

        fun closeWhenIdle() {
            val usesBefore = synchronized(pages) { uses }
            mainHandler.postDelayed(
                {
                    val isIdle = synchronized(pages) {
                        (uses == usesBefore).also { if (it) pages.remove(key, this) }
                    }
                    if (isIdle) close()
                },
                IDLE.inWholeMilliseconds,
            )
        }

        private fun close() {
            forget()
            isLost = true
            webView?.destroy()
            webView = null
        }

        private inner class Client : WebViewClient() {
            override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                isFailed = false
            }

            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                if (!request.isForMainFrame || isOfSite(request)) return false
                // The site has moved, and another one can't be asked for its answers
                if (request.isRedirect) isLost = true
                return true
            }

            // Ads and trackers aren't needed
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                if (request.isForMainFrame || isOfSite(request) || request.url.host == CHECK_HOST) return null
                return WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
            }

            override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                if (request.isForMainFrame) isFailed = true
            }

            override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                // Not handling it kills the app
                close()
                return true
            }

            private fun isOfSite(request: WebResourceRequest): Boolean {
                val url = request.url.toString().toHttpUrlOrNull() ?: return true
                return url.site() == key.origin.toHttpUrlOrNull()?.site()
            }
        }
    }

    private companion object {
        private val nextId = AtomicInteger()
    }
}

/** The part of the host that belongs to one owner, like example.com of i.example.com. */
internal fun HttpUrl.site(): String = topPrivateDomain() ?: host

@Serializable
private data class PageAnswer(
    val url: String = "",
    val status: Int = 0,
    val headers: List<List<String>> = emptyList(),
    val body: String = "",
)

private fun readAnswer(request: Request, answer: String): Response? {
    val page = try {
        Json.decodeFromString<PageAnswer>(answer)
    } catch (e: IllegalArgumentException) {
        logcat(LogPriority.WARN, e) { "Unreadable answer from a web page" }
        return null
    }
    if (page.status !in 200..599) return null
    val headers = Headers.Builder().apply {
        page.headers
            // The body is already unpacked
            .filter { it.size == 2 && it[0].lowercase() !in setOf("content-encoding", "content-length") }
            .forEach { (name, value) -> addUnsafeNonAscii(name, value) }
    }.build()
    return Response.Builder()
        // The site may have led on to another address
        .request(page.url.toHttpUrlOrNull()?.let { request.newBuilder().url(it).build() } ?: request)
        .protocol(Protocol.HTTP_1_1)
        .code(page.status)
        .message("")
        .headers(headers)
        .body(Base64.decode(page.body, Base64.DEFAULT).toResponseBody(headers["Content-Type"]?.toMediaTypeOrNull()))
        .build()
}

private fun fetchScript(id: Int, request: Request): String {
    val body = request.body?.let { requestBody ->
        val buffer = Buffer()
        requestBody.writeTo(buffer)
        buffer.readByteArray()
    }
    val options = buildJsonObject {
        put("id", id)
        put("origin", request.url.origin())
        put("url", request.url.toString())
        put("method", request.method)
        put("referrer", request.header("Referer"))
        put("body", body?.let { Base64.encodeToString(it, Base64.NO_WRAP) })
        putJsonObject("headers") {
            request.headers.names()
                .filter { it.lowercase() !in BROWSER_HEADERS }
                .forEach { put(it, request.headers.values(it).joinToString(", ")) }
            request.body?.contentType()?.let { put("Content-Type", it.toString()) }
        }
    }
    return FETCH_SCRIPT.replace("OPTIONS", options.toString())
}

private const val CHECK = "check"
private const val UNREACHABLE = "unreachable"
private const val FAILED = "failed"
private const val CHECK_HOST = "challenges.cloudflare.com"
private const val MAX_REQUESTS = 6
private const val MAX_FAILURES = 4
private val TIMEOUT = 40.seconds
private val CHECK_TIMEOUT = 15.seconds
private val SCRIPT_TIMEOUT = 2.seconds
private val POLL = 200.milliseconds
private val IDLE = 60.seconds

/** Set by the browser itself. */
private val BROWSER_HEADERS = setOf(
    "accept-encoding",
    "connection",
    "content-length",
    "content-type",
    "cookie",
    "host",
    "origin",
    "referer",
    "user-agent",
)

/**
 * Starts the request the first time it runs on a page and returns the answer once it's there. A check that is passed
 * opens the page anew, where it starts over.
 */
private val FETCH_SCRIPT = """
    (() => {
        const options = OPTIONS;
        if (location.origin !== options.origin || !document.body) return null;
        if (window._cf_chl_opt || document.title === "Just a moment...") return "$CHECK";
        const answers = window.animegaAnswers = window.animegaAnswers || {};
        if (options.id in answers) {
            const answer = answers[options.id];
            if (answer !== null) answers[options.id] = null;
            return answer;
        }
        answers[options.id] = null;
        (async () => {
            const init = { method: options.method, headers: options.headers, credentials: "include" };
            if (options.body !== null) {
                init.body = Uint8Array.from(atob(options.body), (char) => char.charCodeAt(0));
            }
            if (options.referrer !== null && options.referrer.startsWith(location.origin)) {
                init.referrer = options.referrer;
                init.referrerPolicy = "unsafe-url";
            }
            // A connection that was cut often works the next time
            const attempts = options.method === "GET" ? 4 : 1;
            let response;
            for (let attempt = 1; !response; attempt++) {
                try {
                    response = await fetch(options.url, init);
                } catch (error) {
                    if (attempt >= attempts) throw error;
                    await new Promise((resolve) => setTimeout(resolve, 300 * attempt));
                }
            }
            if (Number(response.headers.get("content-length")) > 32 * 1024 * 1024) throw new Error("Too big");
            const bytes = new Uint8Array(await response.arrayBuffer());
            let text = "";
            for (let start = 0; start < bytes.length; start += 32768) {
                text += String.fromCharCode.apply(null, bytes.subarray(start, start + 32768));
            }
            answers[options.id] = JSON.stringify({
                url: response.url,
                status: response.status,
                headers: [...response.headers],
                body: btoa(text),
            });
        })().catch(() => { answers[options.id] = "$FAILED"; });
        return null;
    })();
""".trimIndent()
