package eu.kanade.tachiyomi.data.anilist

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.data.track.TrackerManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.transformLatest
import kotlinx.serialization.json.Json
import logcat.LogPriority
import tachiyomi.core.common.preference.Preference
import tachiyomi.core.common.preference.PreferenceStore
import tachiyomi.core.common.util.system.logcat
import kotlin.time.Duration.Companion.minutes

/** The AniList account that's logged in, with its picture. */
@Inject
@SingleIn(AppScope::class)
class AniListAccounts(
    trackerManager: TrackerManager,
    private val lookup: AniListLookup,
    private val preferenceStore: PreferenceStore,
    private val json: Json,
) {

    private val aniList = trackerManager.aniList

    /** The user that was asked for last, and when. */
    private var refreshed: Pair<String, Long>? = null

    /** Null while nobody is logged in. What was known last time comes first. */
    val current: Flow<AniListAccount?> = aniList.isLoggedInFlow
        .distinctUntilChanged()
        .transformLatest { isLoggedIn ->
            if (!isLoggedIn) {
                emit(null)
                return@transformLatest
            }
            val userId = aniList.getUsername()
            val stored = preferenceStore.getString(Preference.appStateKey("anilist_profile_$userId"), "")
            emit(account(readUser(stored.get())))
            val now = System.currentTimeMillis()
            val isRecent = refreshed?.let { (user, at) ->
                user == userId && now - at < REFRESH_INTERVAL.inWholeMilliseconds
            } ?: false
            if (isRecent) return@transformLatest
            try {
                val user = lookup.user(userId.toLongOrNull() ?: return@transformLatest)
                stored.set(json.encodeToString(user))
                refreshed = userId to now
                emit(account(user))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logcat(LogPriority.WARN, e) { "Failed to load the AniList profile" }
            }
        }
        .distinctUntilChanged()

    private fun readUser(stored: String): AniListUser? {
        if (stored.isEmpty()) return null
        return runCatching { json.decodeFromString<AniListUser>(stored) }.getOrNull()
    }

    private fun account(user: AniListUser?) = AniListAccount(
        name = aniList.getDisplayUsername().ifBlank { aniList.name },
        user = user,
        loginEndsAt = aniList.loadOAuth()?.expires,
    )
}

/**
 * @property user null until it's loaded for the first time.
 * @property loginEndsAt when AniList asks to log in again, in milliseconds since 1970.
 */
data class AniListAccount(val name: String, val user: AniListUser?, val loginEndsAt: Long?) {
    val avatarUrl: String? get() = user?.avatar?.large
}

private val REFRESH_INTERVAL = 10.minutes
