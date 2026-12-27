package eu.kanade.tachiyomi.network.interceptor

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import logcat.LogPriority
import okhttp3.Headers
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import tachiyomi.core.common.util.system.logcat
import java.io.IOException
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Semaphore
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/**
 * Sends requests from within a web page of their site. Some sites accept a passed Cloudflare check only from the
 * browser it was passed in, and some networks cut the app's own connections to a site but not those of a browser.
 *
 * The page of a site stays open for a while, as a list is followed by all of its covers.
 */
internal class WebPageFetcher(
    private val createWebView: (Request) -> WebView,
) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val slots = Semaphore(MAX_REQUESTS)
    private val pages = mutableMapOf<PageKey, Page>()

    /**
     * Returns null if the web page isn't let through either. Must not be called on the main thread.
     *
     * @param isCanceled whether nobody waits for the answer any more.
     */
    fun fetch(request: Request, isCanceled: () -> Boolean): Response? {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(TIMEOUT_SECONDS)
        fun <T> waitFor(poll: () -> T?): T? {
            while (System.nanoTime() < deadline) {
                if (isCanceled()) throw IOException("Canceled")
                poll()?.let { return it }
            }
            return null
        }

        waitFor { slots.tryAcquire(POLL_MILLIS, TimeUnit.MILLISECONDS).takeIf { it } } ?: return null
        val answer = try {
            val key = PageKey(request.siteUrl(), request.header("User-Agent"))
            val page = synchronized(pages) { pages.getOrPut(key) { Page(key, request) }.also { it.uses++ } }
            val id = nextId.incrementAndGet()
            val answers = ArrayBlockingQueue<String>(1)
            page.waiting[id] = answers
            page.run(fetchScript(id, request))
            try {
                waitFor { answers.poll(POLL_MILLIS, TimeUnit.MILLISECONDS) }
            } finally {
                page.waiting.remove(id)
                page.closeWhenIdle()
            }
        } finally {
            slots.release()
        }
        if (answer.isNullOrEmpty()) return null
        return try {
            readAnswer(request, answer)
        } catch (e: IllegalArgumentException) {
            logcat(LogPriority.WARN, e) { "Unreadable answer from a web page" }
            null
        }
    }

    private data class PageKey(val siteUrl: String, val userAgent: String?)

    /** An empty page of the site itself, so none of its scripts and ads are loaded. */
    @SuppressLint("SetJavaScriptEnabled", "AddJavascriptInterface")
    private inner class Page(private val key: PageKey, request: Request) {

        /** How often it was asked for, to notice that it was used again. Guarded by [pages]. */
        var uses = 0

        val waiting = ConcurrentHashMap<Int, ArrayBlockingQueue<String>>()

        // Both are only used on the main thread. The scripts are null once they can run right away
        private var webView: WebView? = null
        private var scriptsToRun: MutableList<String>? = mutableListOf()

        init {
            mainHandler.post { webView = open(request) }
        }

        private fun open(request: Request) = createWebView(request).apply {
            addJavascriptInterface(
                object {
                    @Suppress("unused")
                    @JavascriptInterface
                    fun onAnswer(id: Int, answer: String) {
                        waiting[id]?.offer(answer)
                    }
                },
                BRIDGE,
            )
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView, url: String?) {
                    scriptsToRun?.forEach { view.evaluateJavascript(it, null) }
                    scriptsToRun = null
                }

                override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                    // Not handling it kills the app
                    close()
                    return true
                }
            }
            loadDataWithBaseURL(key.siteUrl, "<html></html>", "text/html", "utf-8", null)
        }

        fun run(script: String) {
            mainHandler.post { scriptsToRun?.add(script) ?: webView?.evaluateJavascript(script, null) }
        }

        fun closeWhenIdle() {
            val usesBefore = synchronized(pages) { uses }
            mainHandler.postDelayed(
                {
                    val isIdle = synchronized(pages) {
                        (uses == usesBefore && waiting.isEmpty()).also { if (it) pages.remove(key, this) }
                    }
                    if (isIdle) close()
                },
                IDLE_MILLIS,
            )
        }

        private fun close() {
            synchronized(pages) { pages.remove(key, this) }
            waiting.values.forEach { it.offer("") }
            webView?.destroy()
            webView = null
        }
    }

    private companion object {
        private val nextId = AtomicInteger()
    }
}

private fun Request.siteUrl(): String {
    return url.newBuilder().encodedPath("/").query(null).fragment(null).build().toString()
}

@Serializable
private data class PageAnswer(
    val status: Int = 0,
    val headers: List<List<String>> = emptyList(),
    val body: String = "",
)

private fun readAnswer(request: Request, answer: String): Response? {
    val page = Json.decodeFromString<PageAnswer>(answer)
    if (page.status !in 200..599) return null
    val headers = Headers.Builder().apply {
        page.headers
            // The body is already unpacked
            .filter { it.size == 2 && it[0].lowercase() !in setOf("content-encoding", "content-length") }
            .forEach { (name, value) -> addUnsafeNonAscii(name, value) }
    }.build()
    if (headers["cf-mitigated"] == "challenge") return null
    return Response.Builder()
        .request(request)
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

private const val BRIDGE = "animega"
private const val MAX_REQUESTS = 6
private const val TIMEOUT_SECONDS = 30L
private const val POLL_MILLIS = 250L
private const val IDLE_MILLIS = 30_000L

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

private val FETCH_SCRIPT = """
    (async () => {
        const options = OPTIONS;
        try {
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
            const bytes = new Uint8Array(await response.arrayBuffer());
            let text = "";
            for (let start = 0; start < bytes.length; start += 32768) {
                text += String.fromCharCode.apply(null, bytes.subarray(start, start + 32768));
            }
            $BRIDGE.onAnswer(options.id, JSON.stringify({
                status: response.status,
                headers: [...response.headers],
                body: btoa(text),
            }));
        } catch (error) {
            $BRIDGE.onAnswer(options.id, "");
        }
    })();
""".trimIndent()
