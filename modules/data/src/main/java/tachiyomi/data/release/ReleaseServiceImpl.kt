package tachiyomi.data.release

import android.os.Build
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.network.GET
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.network.awaitSuccess
import eu.kanade.tachiyomi.network.parseAs
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.release.interactor.GetApplicationRelease
import tachiyomi.domain.release.model.Release
import tachiyomi.domain.release.service.ReleaseService

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class ReleaseServiceImpl(
    private val networkService: NetworkHelper,
    private val json: Json,
) : ReleaseService {

    override suspend fun latest(arguments: GetApplicationRelease.Arguments): Release? {
        val release = with(json) {
            networkService.client
                .newCall(GET("https://api.github.com/repos/${arguments.repository}/releases/latest"))
                .awaitSuccess()
                .parseAs<GithubRelease>()
        }
        val download = getDownload(release = release) ?: return null

        return Release(
            version = release.version,
            info = notesSinceInstalled(release, arguments).replace(gitHubUsernameMentionRegex) { mention ->
                "[${mention.value}](https://github.com/${mention.value.substring(1)})"
            },
            releaseLink = release.releaseLink,
            downloadLink = download.downloadLink,
            downloadSize = download.size,
        )
    }

    /** Who skipped some versions reads about those too. Without them, the notes of [latest] have to do. */
    private suspend fun notesSinceInstalled(
        latest: GithubRelease,
        arguments: GetApplicationRelease.Arguments,
    ): String {
        if (latest.version.removePrefix("v") == arguments.versionName.removePrefix("v")) return latest.info
        return try {
            val releases = with(json) {
                networkService.client
                    .newCall(
                        GET("https://api.github.com/repos/${arguments.repository}/releases?per_page=$SHOWN_VERSIONS"),
                    )
                    .awaitSuccess()
                    .parseAs<List<GithubRelease>>()
            }
            releases.notesSince(arguments.versionName, limit = SHOWN_VERSIONS).ifBlank { latest.info }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logcat(LogPriority.WARN, e) { "Failed to load the notes of the skipped versions" }
            latest.info
        }
    }

    private fun getDownload(release: GithubRelease): GitHubAsset? {
        val map = release.assets.associate { asset ->
            BUILD_TYPES.find { "-$it" in asset.name } to asset
        }

        return map[Build.SUPPORTED_ABIS[0]] ?: map[null]
    }

    companion object {
        private const val SHOWN_VERSIONS = 4

        private val BUILD_TYPES = listOf("arm64-v8a", "armeabi-v7a", "x86_64", "x86")

        /**
         * Regular expression that matches a mention to a valid GitHub username, like it's
         * done in GitHub Flavored Markdown. It follows these constraints:
         *
         * - Alphanumeric with single hyphens (no consecutive hyphens)
         * - Cannot begin or end with a hyphen
         * - Max length of 39 characters
         *
         * Reference: https://stackoverflow.com/a/30281147
         */
        private val gitHubUsernameMentionRegex = """\B@([a-z0-9](?:-(?=[a-z0-9])|[a-z0-9]){0,38}(?<=[a-z0-9]))"""
            .toRegex(RegexOption.IGNORE_CASE)
    }
}
