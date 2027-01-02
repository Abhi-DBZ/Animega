// Adapted from Cloudstream (https://github.com/recloudstream/cloudstream), GPL-3.0

package com.lagradost.cloudstream3.network

import android.webkit.CookieManager
import com.lagradost.cloudstream3.USER_AGENT
import com.lagradost.cloudstream3.app
import com.lagradost.nicehttp.cookies
import kotlinx.coroutines.runBlocking
import okhttp3.Headers
import okhttp3.Headers.Companion.toHeaders
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import java.net.URI
import java.util.concurrent.ConcurrentHashMap

/** Passes Cloudflare's check in a web page in the background, for Cloudstream extensions that ask for it. */
class CloudflareKiller : Interceptor {

    val savedCookies: MutableMap<String, Map<String, String>> = ConcurrentHashMap()

    fun getCookieHeaders(url: String): Headers =
        headersWith(webViewUserAgent(WebViewResolver.webViewUserAgent), savedCookies[URI(url).host].orEmpty())

    override fun intercept(chain: Interceptor.Chain): Response = runBlocking {
        val request = chain.request()
        savedCookies[request.url.host]?.let { return@runBlocking proceed(request, it) }

        val response = chain.proceed(request)
        if (response.code !in ERROR_CODES || response.header("Server") !in CLOUDFLARE_SERVERS) {
            return@runBlocking response
        }
        response.close()
        passCheck(request) ?: chain.proceed(request)
    }

    private suspend fun passCheck(request: Request): Response? {
        if (!findSavedCookies(request)) {
            WebViewResolver(
                // Never stops because of an address, only once the cookie is there
                Regex(".^"),
                // The check needs the user agent of the web page
                userAgent = null,
                useOkhttp = false,
                additionalUrls = listOf(Regex(".")),
            ).resolveUsingWebView(request.url.toString()) { findSavedCookies(request) }
        }
        return savedCookies[request.url.host]?.let { proceed(request, it) }
    }

    private fun findSavedCookies(request: Request): Boolean {
        val cookies = try {
            CookieManager.getInstance().getCookie(request.url.toString())
        } catch (_: Exception) {
            // No WebView on this device
            null
        }
        if (cookies == null || "cf_clearance" !in cookies) return false
        savedCookies[request.url.host] = parseCookieMap(cookies)
        return true
    }

    private suspend fun proceed(request: Request, cookies: Map<String, String>): Response {
        val headers = headersWith(
            request.headers.toMap() + webViewUserAgent(WebViewResolver.getWebViewUserAgent()),
            cookies + request.cookies,
        )
        // Not queued: requests waiting here hold the places of their host, so it might never start
        return app.baseClient.newCall(request.newBuilder().headers(headers).build()).execute()
    }

    private fun webViewUserAgent(userAgent: String?): Map<String, String> =
        userAgent?.let { mapOf("user-agent" to it) }.orEmpty()

    private fun headersWith(headers: Map<String, String>, cookies: Map<String, String>): Headers {
        val cookie = cookies.entries.joinToString(" ") { "${it.key}=${it.value};" }
        // By name whatever its case, as the site would get two user agents otherwise
        val all = sortedMapOf<String, String>(String.CASE_INSENSITIVE_ORDER)
        all["user-agent"] = USER_AGENT
        all.putAll(headers)
        if (cookie.isNotEmpty()) all["cookie"] = cookie
        return all.toHeaders()
    }

    companion object {
        private val ERROR_CODES = listOf(403, 503)
        private val CLOUDFLARE_SERVERS = listOf("cloudflare-nginx", "cloudflare")

        fun parseCookieMap(cookie: String): Map<String, String> = cookie.split(";")
            .associate { it.substringBefore("=").trim() to it.substringAfter("=", "").trim() }
            .filter { it.key.isNotBlank() && it.value.isNotBlank() }
    }
}
