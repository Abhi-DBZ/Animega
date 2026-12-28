package eu.kanade.tachiyomi.network.interceptor

import android.content.Context
import eu.kanade.tachiyomi.network.AndroidCookieJar
import eu.kanade.tachiyomi.network.NetworkPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import java.io.IOException
import java.net.ProtocolException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * Asks sites through their web page if they, or the network, refuse the app itself. The page passes a Cloudflare check
 * by itself if it can. If not, the user has to pass it once on the web page, which shares its cookies.
 */
class CloudflareInterceptor(
    private val context: Context,
    private val cookieManager: AndroidCookieJar,
    private val preferences: NetworkPreferences,
    private val plainClient: OkHttpClient,
    private val closeIdleConnections: () -> Unit,
    private val scope: CoroutineScope,
    defaultUserAgentProvider: () -> String,
) : WebViewInterceptor(context, scope, defaultUserAgentProvider) {

    private val webPageFetcher = WebPageFetcher(::createWebView)

    // The hosts that are asked through their web page. They are kept for the next start, as finding out takes long
    // where the network lets the app wait
    private val webPageHosts = ConcurrentHashMap.newKeySet<String>().apply { addAll(preferences.webPageHosts.get()) }

    // When it was last checked whether the app itself is let in by a host after all
    private val probedSince = ConcurrentHashMap<String, TimeMark>()

    // The hosts that couldn't be reached either way, which then aren't tried on a web page again for a while
    private val unreachableSince = ConcurrentHashMap<String, TimeMark>()

    private val probeClient by lazy {
        plainClient.newBuilder().callTimeout(PROBE_TIMEOUT_SECONDS, TimeUnit.SECONDS).build()
    }

    override fun shouldIntercept(response: Response): Boolean {
        return !preferences.enableFlareSolverr.get() && response.isCloudflareChallenge()
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        // Parts of big files are too much for a web page
        if (request.header("Range") != null || request.header("Upgrade") != null) return super.intercept(chain)
        if (preferences.enableFlareSolverr.get()) return chain.proceed(request)

        val host = request.url.host
        if (host in webPageHosts) {
            fetchOnWebPage(chain, request)?.let { return it }
            setUsesWebPage(host, false)
            throw networkFailure()
        }

        val error = try {
            // A page opens at once where the network lets the app wait
            val response = chain.withConnectTimeout(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .proceed(request.newBuilder().tag(RefusalTag::class.java, RefusalTag).build())
            if (!response.isCloudflareChallenge()) return response
            response.close()
            null
        } catch (_: CloudflareChallengeException) {
            null
        } catch (e: IOException) {
            if (chain.call().isCanceled() || !isCutOff(request, e)) throw e
            e
        }

        // A server that is down for the app mostly is for the page too, so it has to show up soon
        val page = fetchOnWebPage(chain, request, openTimeout = if (error == null) null else OPEN_TIMEOUT)
        if (page == null) {
            unreachableSince[host] = TimeSource.Monotonic.markNow()
            throw error ?: networkFailure()
        }
        setUsesWebPage(host, true)
        return page
    }

    /** Passes the check on the web page for a request that only the app itself can send. */
    override fun intercept(chain: Interceptor.Chain, request: Request, response: Response): Response {
        response.close()
        fetchOnWebPage(chain, request.toSiteRequest())?.close()
        // The site remembers which connections were refused
        closeIdleConnections()
        return chain.proceed(request)
    }

    /** Whether the network, and not the site, seems to have ended a request that can be sent again without harm. */
    private fun isCutOff(request: Request, error: IOException): Boolean {
        if (!request.isHttps || request.method != "GET") return false
        if (unreachableSince[request.url.host]?.let { it.elapsedNow() < RETRY_UNREACHABLE_AFTER } == true) return false
        return error is SocketException || error is SocketTimeoutException || error is SSLException
    }

    /** Goes back to the faster way if the app itself is let in, like with a freshly passed check. */
    private fun probeSometimes(request: Request) {
        if (!isProbeDue(request.url.host)) return
        scope.launch(Dispatchers.IO) {
            // The site remembers which connections were refused
            closeIdleConnections()
            if (isLetIn(request)) setUsesWebPage(request.url.host, false)
        }
    }

    private fun isProbeDue(host: String): Boolean {
        var isDue = false
        probedSince.compute(host) { _, last ->
            isDue = last == null || last.elapsedNow() >= PROBE_AGAIN_AFTER
            if (isDue) TimeSource.Monotonic.markNow() else last
        }
        return isDue
    }

    private fun isLetIn(request: Request): Boolean {
        val probe = if (request.method == "GET") request else request.toSiteRequest()
        return try {
            probeClient.newCall(probe).execute().use { !it.isCloudflareChallenge() }
        } catch (_: IOException) {
            false
        }
    }

    private fun setUsesWebPage(host: String, value: Boolean) {
        val isChanged = if (value) webPageHosts.add(host) else webPageHosts.remove(host)
        if (isChanged) preferences.webPageHosts.set(webPageHosts.toSet())
    }

    /**
     * Returns null if the page can't be reached.
     *
     * @param openTimeout how long it may take until something of the page is there, null for as long as an answer.
     */
    private fun fetchOnWebPage(chain: Interceptor.Chain, request: Request, openTimeout: Duration? = null): Response? {
        if (!prepareWebView()) return null
        val isCanceled = chain.call()::isCanceled
        val result = if (openTimeout == null) {
            webPageFetcher.fetch(request, isCanceled = isCanceled)
        } else {
            webPageFetcher.fetch(request, openTimeout, isCanceled)
        }
        return when (result) {
            is WebPageFetcher.Result.Answer -> {
                // Written now, as a pass earned just before the app is closed would be lost
                cookieManager.flush()
                probeSometimes(request)
                result.response
            }

            WebPageFetcher.Result.CheckNeeded -> throw IOException(
                context.stringResource(MR.strings.information_cloudflare_bypass_failure),
                CloudflareBypassException(context.stringResource(TLMR.strings.flare_solver_error_webview)),
            )

            WebPageFetcher.Result.Unreachable -> null
        }
    }

    private fun networkFailure() = IOException(context.stringResource(TLMR.strings.flare_network_blocked))

    /** Asks for the main page of the same site. */
    private fun Request.toSiteRequest(): Request {
        return Request.Builder()
            .url(url.newBuilder().encodedPath("/").query(null).fragment(null).build())
            .apply { header("User-Agent")?.let { header("User-Agent", it) } }
            .build()
    }
}

/** Marks requests whose [CloudflareInterceptor] wants to know first that the site asks for a check. */
private object RefusalTag

private class CloudflareChallengeException : ProtocolException("Cloudflare check")

/**
 * Ends a request that is answered with a Cloudflare check before the interceptors of an extension see it. Some of them
 * would throw a passed check away.
 */
internal class CloudflareChallengeDetector : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val response = chain.proceed(request)
        if (request.tag(RefusalTag::class.java) == null || !response.isCloudflareChallenge()) return response
        response.close()
        throw CloudflareChallengeException()
    }
}

/** An origin like a web page knows it, without the port if it's the usual one. */
internal fun HttpUrl.origin(): String {
    return if (port == HttpUrl.defaultPort(scheme)) "$scheme://$host" else "$scheme://$host:$port"
}

/**
 * Whether [this] is a Cloudflare challenge page, told by the cf-mitigated header as Cloudflare documents:
 * https://developers.cloudflare.com/cloudflare-challenges/challenge-types/challenge-pages/detect-response/
 */
fun Response.isCloudflareChallenge(): Boolean =
    header("cf-mitigated") == "challenge" && header("Server") in SERVER_CHECK

private val SERVER_CHECK = arrayOf("cloudflare-nginx", "cloudflare")
private const val CONNECT_TIMEOUT_SECONDS = 10
private const val PROBE_TIMEOUT_SECONDS = 6L
private val OPEN_TIMEOUT = 10.seconds
private val RETRY_UNREACHABLE_AFTER = 10.minutes
private val PROBE_AGAIN_AFTER = 10.minutes

// TLMR -->
class CloudflareBypassException(message: String? = null, cause: Throwable? = null) : Exception(message, cause)

/** Whether this comes from a Cloudflare check that has to be passed on the web page itself. */
val Throwable.needsCloudflareCheck: Boolean
    get() = generateSequence(this) { it.cause }.take(MAX_CAUSES).any { it is CloudflareBypassException }

private const val MAX_CAUSES = 10
// <-- TLMR
