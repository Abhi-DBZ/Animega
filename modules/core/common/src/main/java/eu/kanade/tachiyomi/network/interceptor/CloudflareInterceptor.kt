package eu.kanade.tachiyomi.network.interceptor

import android.annotation.SuppressLint
import android.content.Context
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.webkit.ScriptHandler
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import eu.kanade.tachiyomi.network.AndroidCookieJar
import eu.kanade.tachiyomi.network.NetworkPreferences
import eu.kanade.tachiyomi.util.system.isOutdated
import eu.kanade.tachiyomi.util.system.toWebViewHeaders
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.coroutines.CoroutineScope
import logcat.LogPriority
import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.core.common.util.system.logcat
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.ReentrantReadWriteLock
import kotlin.concurrent.read
import kotlin.concurrent.write

class CloudflareInterceptor(
    private val context: Context,
    private val cookieManager: AndroidCookieJar,
    private val preferences: NetworkPreferences,
    private val plainClient: OkHttpClient,
    private val closeIdleConnections: () -> Unit,
    scope: CoroutineScope,
    defaultUserAgentProvider: () -> String,
) : WebViewInterceptor(context, scope, defaultUserAgentProvider) {

    private val executor = ContextCompat.getMainExecutor(context)

    // Requests to a host share its lock while a challenge is solved under it alone, so concurrent requests wait for
    // one WebView instead of each opening their own
    private val hostLocks = ConcurrentHashMap<String, ReentrantReadWriteLock>()

    // When a challenge of a host last couldn't be solved. The requests that waited for it meanwhile fail with it, as
    // solving it again for each would get in the way of the user passing it on the web page
    private val hostFailures = ConcurrentHashMap<String, HostFailure>()

    private val webPageFetcher = WebPageFetcher(::createWebView)

    // Whether the hosts with a passed check are asked through their web page, true, or by the app itself
    private val usesWebPage = ConcurrentHashMap<String, Boolean>()
    private val webPageLocks = ConcurrentHashMap<String, Any>()

    private val probeClient by lazy {
        plainClient.newBuilder().callTimeout(PROBE_TIMEOUT_SECONDS, TimeUnit.SECONDS).build()
    }

    private val listenerScript = """
        addEventListener("message", ({data}) => {
            if (data?.source === "cloudflare-challenge") {
                mihon?.postMessage(data.event);
            }
        })
    """.trimIndent()

    override fun shouldIntercept(response: Response): Boolean {
        // TLMR -->
        if (preferences.enableFlareSolverr.get()) {
            return false
        }
        // <-- TLMR

        return response.isCloudflareChallenge()
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        // Before anything else, as some extensions throw the passed check away when the site refuses the app itself
        if (canUseWebPage(request) && needsWebPage(request)) {
            fetchOnWebPage(chain, request)?.let { return it }
        }

        val startedAt = System.nanoTime()
        val lock = hostLocks.computeIfAbsent(request.url.host) { ReentrantReadWriteLock() }

        val (response, clearance) = lock.read {
            val response = try {
                chain.proceed(request)
            } catch (e: IOException) {
                // The network may cut the app's connection but let the web page through
                if (chain.call().isCanceled() || !canUseWebPage(request)) throw e
                if (usesWebPage.put(request.url.host, true) == true) throw e
                null
            }
            if (response == null) return@read null to null
            if (!shouldIntercept(response)) return response
            response to clearance(request.url)
        }

        if (response == null) {
            return fetchOnWebPage(chain, request)
                ?: throw IOException(context.stringResource(TLMR.strings.flare_network_blocked))
        }

        // write releases the read hold of a request made from within another to the same host, like an extension
        // refreshing a token, which would otherwise wait on itself
        lock.write {
            // Another request may have solved the challenge while this one waited
            if (isCleared(request.url, clearance)) {
                response.close()
            } else if (hostFailures[request.url.host]?.let { it.at - startedAt > 0 } == true) {
                response.close()
                val error = hostFailures.getValue(request.url.host).error
                throw IOException(error.message, error.cause)
            } else {
                if (!prepareWebView()) return response
                try {
                    // The site may still accept the pass from its web page only
                    if (canUseWebPage(request) && usesWebPage.put(request.url.host, true) != true) {
                        fetchOnWebPage(chain, request)?.let { page ->
                            response.close()
                            return page
                        }
                    }
                    solve(chain, request, response, clearance)
                } catch (e: IOException) {
                    hostFailures[request.url.host] = HostFailure(System.nanoTime(), e)
                    throw e
                }
            }
        }

        return proceedCleared(chain, request)
    }

    override fun intercept(chain: Interceptor.Chain, request: Request, response: Response): Response {
        solve(chain, request, response, clearance(request.url))
        return proceedCleared(chain, request)
    }

    /**
     * Whether [request] can be sent by a web page: only where a check was passed, and not for parts of big files, as
     * the answer is kept in memory.
     */
    private fun canUseWebPage(request: Request): Boolean {
        return !preferences.enableFlareSolverr.get() &&
            request.header("Range") == null &&
            request.header("Upgrade") == null &&
            !clearance(request.url).isNullOrBlank()
    }

    /** Finds out once for each host if the app itself is let in with the passed check. */
    private fun needsWebPage(request: Request): Boolean {
        val host = request.url.host
        usesWebPage[host]?.let { return it }
        return synchronized(webPageLocks.computeIfAbsent(host) { Any() }) {
            usesWebPage.getOrPut(host) { !isLetIn(request) }
        }
    }

    private fun isLetIn(request: Request): Boolean {
        val probe = if (request.method == "GET") {
            request
        } else {
            Request.Builder()
                .url(request.url.newBuilder().encodedPath("/").query(null).build())
                .apply { request.header("User-Agent")?.let { header("User-Agent", it) } }
                .build()
        }
        return try {
            probeClient.newCall(probe).execute().use { !it.isCloudflareChallenge() }
        } catch (_: IOException) {
            false
        }
    }

    private fun fetchOnWebPage(chain: Interceptor.Chain, request: Request): Response? {
        if (!prepareWebView()) return null
        return webPageFetcher.fetch(request, isCanceled = chain.call()::isCanceled)
    }

    /**
     * Asks again now that the check is passed. A site that still refuses the app itself is asked by its web page,
     * where the check was passed.
     */
    private fun proceedCleared(chain: Interceptor.Chain, request: Request): Response {
        // The site remembers which connections were refused
        closeIdleConnections()
        if (!canUseWebPage(request)) {
            val response = chain.proceed(request)
            if (!response.isCloudflareChallenge()) return response
            response.close()
        } else if (!needsWebPage(request)) {
            return chain.proceed(request)
        }
        return fetchOnWebPage(chain, request) ?: throw bypassFailure(
            CloudflareBypassException(context.stringResource(TLMR.strings.flare_solver_error_webview)),
        )
    }

    private fun clearance(url: HttpUrl): String? {
        return cookieManager.get(url).firstOrNull { it.name == "cf_clearance" }?.value
    }

    private fun isCleared(url: HttpUrl, previousClearance: String?): Boolean {
        val clearance = clearance(url)
        return !clearance.isNullOrBlank() && clearance != previousClearance
    }

    private fun solve(chain: Interceptor.Chain, request: Request, response: Response, clearance: String?) {
        try {
            response.close()
            // The earned pass is kept, even if the site refused it once: the check replaces it by a new one, and
            // without it the user would have to pass the check again
            resolveWithWebView(request, clearance, isCanceled = chain.call()::isCanceled)
        }
        // Because OkHttp's enqueue only handles IOExceptions, wrap the exception so that
        // we don't crash the entire app
        catch (e: CloudflareBypassException) {
            throw bypassFailure(e)
        } catch (e: IOException) {
            throw e
        } catch (e: Exception) {
            throw IOException(e)
        }
    }

    private fun bypassFailure(cause: CloudflareBypassException): IOException {
        return IOException(context.stringResource(MR.strings.information_cloudflare_bypass_failure), cause)
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun resolveWithWebView(
        originalRequest: Request,
        originalClearance: String?,
        isCanceled: () -> Boolean,
    ) {
        // We need to lock this thread until the WebView finds the challenge solution url, because
        // OkHttp doesn't support asynchronous interceptors.
        val latch = CountDownLatch(1)

        var webview: WebView? = null
        var listenerScriptHandler: ScriptHandler? = null
        val useIsolatedWorld = WebViewFeature.isFeatureSupported(WebViewFeature.JS_INJECTION_IN_FRAME_AND_WORLD)

        var challengeFound = false
        var cloudflareBypassed = false
        var challengeFailed = false
        var isWebViewOutdated = false
        var isRenderProcessGone = false
        var isUnreachable = false

        val origRequestUrl = originalRequest.url.toString()
        // A WebView can only load a page with GET, and loading the url of another method usually reaches an
        // endpoint that answers GET without a challenge to solve. The clearance covers the whole site, so it's
        // earned on the site's root page instead.
        val challengeUrl = if (originalRequest.method == "GET") {
            origRequestUrl
        } else {
            originalRequest.url.newBuilder().encodedPath("/").query(null).fragment(null).build().toString()
        }
        val headers = originalRequest.headers.toWebViewHeaders()

        executor.execute {
            webview = createWebView(originalRequest)

            fun onChallengeEvent(event: String) {
                when (event) {
                    // The challenge cannot be solved non-interactively, abort.
                    "interactiveBegin" -> latch.countDown()

                    "fail" -> {
                        challengeFailed = true
                        latch.countDown()
                    }
                }
            }

            if (useIsolatedWorld) {
                // An isolated world keeps the bridge out of the page's reach
                val world = WebViewCompat.getExecutionWorld(webview, "mihon")
                val origins = setOf(originalRequest.url.origin())
                WebViewCompat.addWebMessageListener(webview, "mihon", origins, world) { _, message, _, isMainFrame, _ ->
                    if (isMainFrame) message.data?.let(::onChallengeEvent)
                }
                listenerScriptHandler = WebViewCompat.addJavaScriptOnEvent(
                    webview,
                    listenerScript,
                    WebViewCompat.INJECTION_EVENT_DOCUMENT_START,
                    origins,
                    world,
                )
            } else {
                webview.addJavascriptInterface(
                    object {
                        @Suppress("unused")
                        @JavascriptInterface
                        fun postMessage(event: String) = onChallengeEvent(event)
                    },
                    "mihon",
                )
            }

            webview.webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView, url: String) {
                    if (!challengeFailed && isCleared(originalRequest.url, originalClearance)) {
                        cloudflareBypassed = true
                        latch.countDown()
                    }

                    if (url == challengeUrl) {
                        if (!challengeFound) {
                            // The page opened without a check, so the pass from before still counts for it.
                            if (!isUnreachable && !clearance(originalRequest.url).isNullOrBlank()) {
                                cloudflareBypassed = true
                            }
                            latch.countDown()
                        } else if (!useIsolatedWorld) {
                            view.evaluateJavascript(listenerScript, null)
                        }
                    }
                }

                override fun onReceivedHttpError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    errorResponse: WebResourceResponse?,
                ) {
                    if (request?.isForMainFrame == true) {
                        if (errorResponse?.responseHeaders["cf-mitigated"] == "challenge") {
                            // Found the Cloudflare challenge page.
                            challengeFound = true
                        } else {
                            // Unlock thread, the challenge wasn't found.
                            latch.countDown()
                        }
                    }
                }

                override fun onReceivedError(
                    view: WebView,
                    request: WebResourceRequest,
                    error: WebResourceError,
                ) {
                    if (request.isForMainFrame) {
                        isUnreachable = error.errorCode in UNREACHABLE_ERRORS
                        latch.countDown()
                    }
                }

                override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                    // Not handling it kills the app, failing the bypass is enough
                    logcat(LogPriority.ERROR) {
                        "WebView renderer gone during Cloudflare bypass: crashed=${detail.didCrash()}, " +
                            "priority=${detail.rendererPriorityAtExit()}, url=$origRequestUrl"
                    }
                    isRenderProcessGone = true
                    latch.countDown()
                    return true
                }
            }

            webview.loadUrl(challengeUrl, headers)
        }

        // The clearance can come without the page being loaded again, or from the user passing the check on the web
        // page, which shares its cookies
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(CHALLENGE_TIMEOUT_SECONDS)
        while (!latch.await(CLEARANCE_POLL_MILLIS, TimeUnit.MILLISECONDS) && System.nanoTime() < deadline) {
            if (isCanceled() || isCleared(originalRequest.url, originalClearance)) break
        }
        if (!challengeFailed && isCleared(originalRequest.url, originalClearance)) cloudflareBypassed = true

        executor.execute {
            // Only destroy can be called on a WebView whose renderer is gone
            if (!cloudflareBypassed && !isRenderProcessGone) {
                isWebViewOutdated = webview?.isOutdated() == true
            }

            webview?.run {
                if (!isRenderProcessGone) {
                    if (useIsolatedWorld) {
                        WebViewCompat.removeWebMessageListener(
                            this,
                            WebViewCompat.getExecutionWorld(this, "mihon"),
                            "mihon",
                        )
                    } else {
                        removeJavascriptInterface("mihon")
                    }
                    listenerScriptHandler?.remove()
                    stopLoading()
                }
                destroy()
            }
        }

        // Throw exception if we failed to bypass Cloudflare
        if (!cloudflareBypassed) {
            if (isCanceled()) throw IOException("Canceled")
            // No check to pass: the page can't be opened at all
            if (isUnreachable) throw IOException(context.stringResource(TLMR.strings.flare_network_blocked))
            // Prompt user to update WebView if it seems too outdated
            if (isWebViewOutdated) {
                context.toast(MR.strings.information_webview_outdated, Toast.LENGTH_LONG)
            }

            // TLMR -->
            throw CloudflareBypassException(context.stringResource(TLMR.strings.flare_solver_error_webview))
            // <-- TLMR
        }

        cookieManager.flush()
    }
}

private class HostFailure(val at: Long, val error: IOException)

// An origin rule without a port only matches the scheme's default one
private fun HttpUrl.origin(): String {
    return if (port == HttpUrl.defaultPort(scheme)) "$scheme://$host" else "$scheme://$host:$port"
}

val ERROR_CODES = listOf(403, 503)

/**
 * Whether [this] is a Cloudflare challenge page, told by the cf-mitigated header as Cloudflare documents:
 * https://developers.cloudflare.com/cloudflare-challenges/challenge-types/challenge-pages/detect-response/
 */
fun Response.isCloudflareChallenge(): Boolean =
    header("cf-mitigated") == "challenge" && header("Server") in SERVER_CHECK
val SERVER_CHECK = arrayOf("cloudflare-nginx", "cloudflare")

/** What a page fails with when the network doesn't let it through. */
private val UNREACHABLE_ERRORS = setOf(
    WebViewClient.ERROR_HOST_LOOKUP,
    WebViewClient.ERROR_CONNECT,
    WebViewClient.ERROR_TIMEOUT,
    WebViewClient.ERROR_IO,
    WebViewClient.ERROR_FAILED_SSL_HANDSHAKE,
)
private const val CHALLENGE_TIMEOUT_SECONDS = 30L
private const val CLEARANCE_POLL_MILLIS = 500L
private const val PROBE_TIMEOUT_SECONDS = 6L

// TLMR -->
class CloudflareBypassException(message: String? = null, cause: Throwable? = null) : Exception(message, cause)

/** Whether this comes from a Cloudflare check that has to be passed on the web page itself. */
val Throwable.needsCloudflareCheck: Boolean
    get() = generateSequence(this) { it.cause }.take(MAX_CAUSES).any { it is CloudflareBypassException }

private const val MAX_CAUSES = 10
// <-- TLMR
