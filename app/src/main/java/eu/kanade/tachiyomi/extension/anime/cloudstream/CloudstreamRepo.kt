package eu.kanade.tachiyomi.extension.anime.cloudstream

import eu.kanade.tachiyomi.extension.anime.model.AnimeExtension
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import mihon.domain.extension.model.ContentWarning
import mihon.domain.extension.model.ExtensionStore

/** What a repository of Cloudstream extensions consists of: its own file, and lists of extensions. */
internal object CloudstreamRepo {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
    }

    /** Extensions of these repositories aren't signed, so the repository itself stands in for the key. */
    private const val KEY_PREFIX = "cloudstream:"
    private const val LINK_SCHEME = "cloudstreamrepo://"

    fun isStore(store: ExtensionStore): Boolean = store.signingKey.startsWith(KEY_PREFIX)

    /** The links Cloudstream's own button opens have another scheme. */
    fun toWebUrl(url: String): String {
        val link = url.trim()
        if (!link.startsWith(LINK_SCHEME)) return link
        val address = link.removePrefix(LINK_SCHEME)
        return if (address.startsWith("http")) address else "https://$address"
    }

    /** The repository at [indexUrl], or null if [text] isn't one. */
    fun parseStore(indexUrl: String, text: String): ExtensionStore? {
        val element = runCatching { json.parseToJsonElement(text) }.getOrNull()
        val name = when (element) {
            is JsonObject if "pluginLists" in element ->
                json.decodeFromJsonElement(Index.serializer(), element).name

            is JsonArray if element.isNotEmpty() && element.all { it is JsonObject && "internalName" in it } ->
                null

            else -> return null
        }
        return ExtensionStore(
            indexUrl = indexUrl,
            name = name?.takeIf { it.isNotBlank() } ?: nameOf(indexUrl),
            badgeLabel = "Cloudstream",
            signingKey = KEY_PREFIX + indexUrl,
            contact = ExtensionStore.Contact(website = websiteOf(indexUrl), discord = null),
            isLegacy = false,
        )
    }

    /** The lists of extensions the repository with the file [text] names, or null if it's such a list itself. */
    fun parseLists(text: String): List<String>? {
        val element = json.parseToJsonElement(text)
        return if (element is JsonObject) json.decodeFromJsonElement(Index.serializer(), element).pluginLists else null
    }

    fun parseExtensions(store: ExtensionStore, text: String): List<AnimeExtension.Available> =
        (json.parseToJsonElement(text) as JsonArray).mapNotNull { element ->
            // One broken entry shouldn't hide the others
            val plugin = runCatching { json.decodeFromJsonElement(Listing.serializer(), element) }.getOrNull()
            plugin?.takeIf { it.status != STATUS_DOWN && it.url.startsWith("http") }?.toExtension(store)
        }

    private fun Listing.toExtension(store: ExtensionStore) = AnimeExtension.Available(
        name = name.ifBlank { internalName },
        pkgName = packageName(internalName),
        versionName = version.toString(),
        versionCode = version,
        libVersion = 0.0,
        lang = languageTag(language),
        contentWarning = if ("NSFW" in tvTypes.orEmpty()) ContentWarning.NSFW else ContentWarning.SAFE,
        isTorrent = tvTypes?.singleOrNull() == "Torrent",
        signatureHash = store.signingKey,
        repoName = store.name,
        // Which ones it has only shows once it's loaded
        sources = emptyList(),
        apkUrl = url,
        iconUrl = iconUrl.orEmpty().replace("%size%", "128"),
        store = store,
        fileHash = fileHash,
    )

    fun packageName(internalName: String): String =
        AnimeExtension.CLOUDSTREAM_PREFIX + internalName.replace(Regex("[^A-Za-z0-9_.-]"), "_")

    /** As the languages in the settings are written, "all" for none. */
    fun languageTag(language: String?): String {
        val parts = language.orEmpty().trim().split('-', '_')
        if (parts.first().isBlank() || parts.first() == "none") return "all"
        return listOfNotNull(parts.first().lowercase(), parts.getOrNull(1)?.uppercase()).joinToString("-")
    }

    private fun nameOf(indexUrl: String): String {
        val parts = indexUrl.substringAfter("://").split('/')
        // Most are on GitHub, where the address names who made it and what
        return if (parts.size > 3 && "github" in parts.first()) parts[2] else parts.first()
    }

    private fun websiteOf(indexUrl: String): String {
        val parts = indexUrl.substringAfter("://").split('/')
        val isOnGitHub = parts.size > 3 && parts.first() == "raw.githubusercontent.com"
        return if (isOnGitHub) "https://github.com/${parts[1]}/${parts[2]}" else indexUrl
    }

    private const val STATUS_DOWN = 0

    @Serializable
    private data class Index(
        val name: String = "",
        val pluginLists: List<String> = emptyList(),
    )

    @Serializable
    private data class Listing(
        val url: String,
        val status: Int = 1,
        val version: Long = 0,
        val name: String = "",
        val internalName: String,
        val language: String? = null,
        val tvTypes: List<String>? = null,
        val iconUrl: String? = null,
        val fileHash: String? = null,
    )
}
