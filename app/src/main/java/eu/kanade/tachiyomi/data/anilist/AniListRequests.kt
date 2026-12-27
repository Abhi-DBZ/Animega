package eu.kanade.tachiyomi.data.anilist

import android.os.SystemClock
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.network.HttpException
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.network.POST
import eu.kanade.tachiyomi.network.await
import eu.kanade.tachiyomi.network.jsonMime
import kotlinx.coroutines.delay
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.RequestBody.Companion.toRequestBody
import tachiyomi.core.common.util.lang.withIOContext
import java.io.IOException
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * Sends everything the app asks AniList without an account. AniList allows 30 a minute and counts each list in a query
 * on its own, so all of it shares one budget, and what runs in the background leaves some for the page being opened.
 */
@Inject
@SingleIn(AppScope::class)
class AniListRequests(private val network: NetworkHelper) {

    private val budget = RequestBudget(WINDOW.inWholeMilliseconds)

    /**
     * Returns the answer to [query], waiting and asking again when AniList is busy.
     *
     * @param cost how many lists or items the query asks for at its top level.
     */
    suspend fun post(
        query: String,
        variables: JsonObject? = null,
        cost: Int = 1,
        isBackground: Boolean = false,
    ): String = withIOContext {
        val body = buildJsonObject {
            put("query", query)
            if (variables != null) put("variables", variables)
        }.toString()
        var retries = 0
        var answer: String? = null
        while (answer == null) {
            awaitBudget(cost, if (isBackground) BACKGROUND_LIMIT else LIMIT)
            answer = try {
                send(body)
            } catch (e: HttpException) {
                if (retries++ == MAX_RETRIES || (e.code != TOO_MANY_REQUESTS && e.code < SERVER_ERROR)) throw e
                null
            } catch (e: IOException) {
                if (retries++ == MAX_RETRIES) throw e
                null
            }
            if (answer == null) delay(RETRY_DELAY)
        }
        answer
    }

    private suspend fun awaitBudget(cost: Int, limit: Int) {
        while (true) {
            val wait = budget.take(cost, limit, SystemClock.elapsedRealtime())
            if (wait == 0L) return
            delay(wait.milliseconds)
        }
    }

    private suspend fun send(body: String): String {
        val request = POST("https://graphql.anilist.co", body = body.toRequestBody(jsonMime))
        return network.client.newCall(request).await().use { response ->
            if (response.code == TOO_MANY_REQUESTS) {
                val pause = response.header("Retry-After")?.toIntOrNull()?.seconds ?: WINDOW
                budget.block(SystemClock.elapsedRealtime() + pause.inWholeMilliseconds)
            }
            if (!response.isSuccessful) throw HttpException(response.code)
            response.body.string()
        }
    }
}

private const val TOO_MANY_REQUESTS = 429
private const val SERVER_ERROR = 500
private const val MAX_RETRIES = 2

/** A bit less than the 30 AniList allows, as the tracker asks for its own things too. */
private const val LIMIT = 28
private const val BACKGROUND_LIMIT = 20

private val WINDOW = 1.minutes
private val RETRY_DELAY = 1.seconds
