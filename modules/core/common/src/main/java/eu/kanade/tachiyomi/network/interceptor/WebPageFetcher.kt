package eu.kanade.tachiyomi.network.interceptor

import android.annotation.SuppressLint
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
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.Executor
import java.util.concurrent.Semaphore
import java.util.concurrent.TimeUnit

/**
 * Sends requests from within a web page of their site. Some sites accept a passed Cloudflare check only from the
 * browser it was passed in, and refuse the app's own requests even with the same cookies.
 */
internal class WebPageFetcher(
    private val mainExecutor: Executor,
    private val createWebView: (Request) -> WebView,
) {

    private val slots = Semaphore(MAX_PAGES)

    /** Returns null if the web page isn't let through either. Must not be called on the main thread. */
    fun fetch(request: Request): Response? {
        if (!slots.tryAcquire(TIMEOUT_SECONDS, TimeUnit.SECONDS)) return null
        return try {
            fetchOnPage(request)
        } finally {
            slots.release()
        }
    }

    @SuppressLint("SetJavaScriptEnabled", "AddJavascriptInterface")
    private fun fetchOnPage(request: Request): Response? {
        val answers = ArrayBlockingQueue<String>(1)
        var webView: WebView? = null
        val script = fetchScript(request)
        mainExecutor.execute {
            webView = createWebView(request).apply {
                addJavascriptInterface(
                    object {
                        @Suppress("unused")
                        @JavascriptInterface
                        fun onAnswer(answer: String) {
                            answers.offer(answer)
                        }
                    },
                    BRIDGE,
                )
                webViewClient = object : WebViewClient() {
                    private var isSent = false

                    override fun onPageFinished(view: WebView, url: String?) {
                        if (isSent) return
                        isSent = true
                        view.evaluateJavascript(script, null)
                    }

                    override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                        // Not handling it kills the app
                        answers.offer("")
                        return true
                    }
                }
                // An empty page of the site itself, so none of its scripts and ads are loaded
                val origin = request.url.newBuilder().encodedPath("/").query(null).fragment(null).build().toString()
                loadDataWithBaseURL(origin, "<html></html>", "text/html", "utf-8", null)
            }
        }
        val answer = answers.poll(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        mainExecutor.execute { webView?.destroy() }
        if (answer.isNullOrEmpty()) return null
        return try {
            readAnswer(request, answer)
        } catch (e: IllegalArgumentException) {
            logcat(LogPriority.WARN, e) { "Unreadable answer from a web page" }
            null
        }
    }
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

private fun fetchScript(request: Request): String {
    val body = request.body?.let { requestBody ->
        val buffer = Buffer()
        requestBody.writeTo(buffer)
        buffer.readByteArray()
    }
    val options = buildJsonObject {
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
private const val MAX_PAGES = 3
private const val TIMEOUT_SECONDS = 30L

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
            const response = await fetch(options.url, init);
            const bytes = new Uint8Array(await response.arrayBuffer());
            let text = "";
            for (let start = 0; start < bytes.length; start += 32768) {
                text += String.fromCharCode.apply(null, bytes.subarray(start, start + 32768));
            }
            $BRIDGE.onAnswer(JSON.stringify({
                status: response.status,
                headers: [...response.headers],
                body: btoa(text),
            }));
        } catch (error) {
            $BRIDGE.onAnswer("");
        }
    })();
""".trimIndent()
