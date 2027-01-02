package eu.kanade.tachiyomi.extension.anime.cloudstream

import android.content.Context
import android.content.res.AssetManager
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.lagradost.cloudstream3.APIHolder
import com.lagradost.cloudstream3.CloudStreamApp
import com.lagradost.cloudstream3.UnsafeSSL
import com.lagradost.cloudstream3.app
import com.lagradost.cloudstream3.insecureApp
import com.lagradost.cloudstream3.plugins.BasePlugin
import com.lagradost.cloudstream3.plugins.Plugin
import com.lagradost.cloudstream3.utils.extractorApis
import com.lagradost.nicehttp.ignoreAllSSLErrors
import dalvik.system.PathClassLoader
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.domain.source.service.SourcePreferences
import eu.kanade.tachiyomi.extension.InstallStep
import eu.kanade.tachiyomi.extension.anime.model.AnimeExtension
import eu.kanade.tachiyomi.network.GET
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.network.awaitSuccess
import eu.kanade.tachiyomi.network.interceptor.CloudflareInterceptor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.job
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import logcat.LogPriority
import mihon.domain.extension.model.ContentWarning
import okhttp3.CookieJar
import okhttp3.OkHttpClient
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.core.common.util.system.logcat
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import java.util.zip.ZipFile

/**
 * Installs and loads the extensions of Cloudstream repositories. They aren't apps of their own like the
 * others, but files with code that are loaded into this one, so they are kept in the app's own folder.
 */
@Inject
@SingleIn(AppScope::class)
class CloudstreamExtensions(
    private val context: Context,
    private val preferences: SourcePreferences,
    private val networkHelper: NetworkHelper,
) {
    private val json = Json { ignoreUnknownKeys = true }

    private val directory = directory(context)

    /** One at a time: what an extension registers goes into lists they all share. */
    private val mutex = Mutex()

    private val plugins = mutableMapOf<String, BasePlugin>()

    private val installs = ConcurrentHashMap<String, Job>()

    /** Prepares what the extensions share, the first time one is loaded. */
    @OptIn(UnsafeSSL::class)
    private val runtime by lazy {
        CloudStreamApp.context = context.applicationContext
        val client = networkHelper.client.newBuilder().withoutOwnHandling()
        app.baseClient = client.build()
        insecureApp.baseClient = client.ignoreAllSSLErrors().build()
    }

    // Extensions pass checks and keep cookies themselves, the app's would overwrite theirs
    private fun OkHttpClient.Builder.withoutOwnHandling() = apply {
        interceptors().removeAll { it is CloudflareInterceptor }
        cookieJar(CookieJar.NO_COOKIES)
    }

    /** @param alreadyLoaded those loaded before, which are kept if their file is still the same. */
    suspend fun loadExtensions(
        alreadyLoaded: Map<String, AnimeExtension.Loaded>,
    ): List<AnimeExtension.Installed> = withIOContext {
        mutex.withLock {
            directory.listFiles { file -> file.extension == INFO_EXTENSION }.orEmpty()
                .sorted()
                .mapNotNull(::readInfo)
                .map { info ->
                    alreadyLoaded[info.pkgName]
                        ?.takeIf { it.versionCode == info.version && !isFiltered(info) }
                        ?: load(info)
                }
        }
    }

    fun install(
        extension: AnimeExtension.Available,
        onInstalled: (AnimeExtension.Installed) -> Unit,
    ): Flow<InstallStep> = flow {
        val job = currentCoroutineContext().job
        installs[extension.pkgName] = job
        try {
            emit(InstallStep.Downloading)
            val file = File(context.cacheDir, "${extension.pkgName}.part")
            val icon = File(context.cacheDir, "${extension.pkgName}.icon.part")
            try {
                download(extension.apkUrl, file)
                checkFile(file, extension)
                // It works without one
                if (extension.iconUrl.startsWith("http")) downloadIcon(extension.iconUrl, icon)
                emit(InstallStep.Installing)
                onInstalled(mutex.withLock { replace(extension, file, icon) })
            } finally {
                file.delete()
                icon.delete()
            }
            emit(InstallStep.Installed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, e) { "Failed to install ${extension.name}" }
            emit(InstallStep.Error.from(e))
            // Shown until it's tried again
            awaitCancellation()
        } finally {
            installs.remove(extension.pkgName, job)
        }
    }
        .flowOn(Dispatchers.IO)

    fun cancelInstall(pkgName: String) {
        installs.remove(pkgName)?.cancel()
    }

    suspend fun uninstall(pkgName: String) = withIOContext {
        mutex.withLock {
            unload(pkgName)
            directory.listFiles { file -> file.name.substringBeforeLast('.') == pkgName }.orEmpty()
                .forEach(File::delete)
        }
    }

    private suspend fun download(url: String, target: File) {
        networkHelper.client.newCall(GET(url)).awaitSuccess().use { response ->
            target.outputStream().use { response.body.byteStream().copyTo(it) }
        }
    }

    private suspend fun downloadIcon(url: String, target: File) {
        try {
            download(url, target)
        } catch (e: IOException) {
            logcat(LogPriority.WARN, e) { "No icon at $url" }
        }
    }

    private fun checkFile(file: File, extension: AnimeExtension.Available) {
        val expected = extension.fileHash?.removePrefix("sha256-")?.takeIf { it.isNotBlank() }
        if (expected != null && !expected.equals(sha256(file), ignoreCase = true)) {
            throw IOException("The file isn't the one ${extension.store.name} lists. Refresh the list and try again")
        }
        readManifest(file)
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            generateSequence { input.read(buffer).takeIf { it >= 0 } }.forEach { digest.update(buffer, 0, it) }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun readManifest(file: File): Manifest = ZipFile(file).use { zip ->
        val entry = zip.getEntry("manifest.json") ?: throw IOException("This isn't a Cloudstream extension")
        json.decodeFromString<Manifest>(zip.getInputStream(entry).bufferedReader().readText())
    }

    private fun replace(extension: AnimeExtension.Available, file: File, icon: File): AnimeExtension.Installed {
        unload(extension.pkgName)
        directory.mkdirs()
        // Deleted first instead of written over, as the earlier version may still be in use
        val target = File(directory, "${extension.pkgName}.$CODE_EXTENSION")
        target.delete()
        file.copyTo(target, overwrite = true)
        if (icon.length() > 0) icon.copyTo(File(directory, "${extension.pkgName}.$ICON_EXTENSION"), overwrite = true)
        val info = Info(
            name = extension.name,
            pkgName = extension.pkgName,
            version = extension.versionCode,
            lang = extension.lang,
            contentWarning = extension.contentWarning,
            isTorrent = extension.isTorrent,
            signingKey = extension.store.signingKey,
        )
        // Last, as it's what makes it installed
        File(directory, "${extension.pkgName}.$INFO_EXTENSION").writeText(json.encodeToString(info))
        return load(info)
    }

    private fun readInfo(file: File): Info? = try {
        json.decodeFromString<Info>(file.readText())
    } catch (e: Exception) {
        logcat(LogPriority.ERROR, e) { "Unreadable extension ${file.name}" }
        null
    }

    private fun isFiltered(info: Info): Boolean = preferences.applyContentWarningsToInstalled.get() &&
        info.contentWarning !in preferences.enabledContentWarnings.get()

    private fun load(info: Info): AnimeExtension.Installed {
        if (isFiltered(info)) {
            unload(info.pkgName)
            return info.toNotLoaded(AnimeExtension.NotLoaded.Reason.Filtered)
        }
        return try {
            val file = File(directory, "${info.pkgName}.$CODE_EXTENSION")
            // Android 14 and newer don't run code from files that could still be changed
            file.setReadOnly()
            val sources = loadSources(info, file)
            AnimeExtension.Loaded(
                name = info.name,
                pkgName = info.pkgName,
                versionName = info.version.toString(),
                versionCode = info.version,
                libVersion = 0.0,
                lang = info.lang,
                contentWarning = info.contentWarning,
                isTorrent = info.isTorrent,
                isShared = false,
                signatures = listOf(info.signingKey),
                signatureHash = info.signingKey,
                pkgFactory = null,
                sources = sources,
                icon = null,
            )
        } catch (e: Throwable) {
            // Errors too: that's what code made for another version of Cloudstream throws
            logcat(LogPriority.ERROR, e) { "Extension load error: ${info.pkgName}" }
            unload(info.pkgName)
            info.toNotLoaded(AnimeExtension.NotLoaded.Reason.Failed(e.message ?: e.toString(), e.stackTraceToString()))
        }
    }

    private fun loadSources(info: Info, file: File): List<CloudstreamSource> {
        runtime
        unload(info.pkgName)
        val manifest = readManifest(file)
        val loader = PathClassLoader(file.path, context.classLoader)
        val plugin = loader.loadClass(manifest.pluginClassName).getDeclaredConstructor().newInstance() as BasePlugin
        plugin.filename = file.path
        plugins[info.pkgName] = plugin
        if (plugin is Plugin) {
            if (manifest.requiresResources) plugin.resources = loadResources(file)
            plugin.load(context.applicationContext)
        } else {
            plugin.load()
        }

        val openSettings = (plugin as? Plugin)?.openSettings
        val apis = APIHolder.allProviders.withLock {
            APIHolder.allProviders.toList().filter { it.sourcePlugin == file.path }
        }
        val pluginName = info.pkgName.removePrefix(AnimeExtension.CLOUDSTREAM_PREFIX)
        return apis
            .map { api ->
                if (openSettings == null) {
                    CloudstreamSource(api, pluginName, info.lang)
                } else {
                    ConfigurableCloudstreamSource(api, pluginName, info.lang, openSettings)
                }
            }
            .distinctBy { it.id }
    }

    // Android has no other way to read the resources of a file that isn't an app
    private fun loadResources(file: File): Resources {
        val assets = AssetManager::class.java.getDeclaredConstructor().newInstance()
        AssetManager::class.java.getMethod("addAssetPath", String::class.java).invoke(assets, file.path)
        @Suppress("DEPRECATION")
        return Resources(assets, context.resources.displayMetrics, context.resources.configuration)
    }

    private fun unload(pkgName: String) {
        val plugin = plugins.remove(pkgName) ?: return
        try {
            plugin.beforeUnload()
        } catch (e: Throwable) {
            logcat(LogPriority.WARN, e) { "$pkgName failed to unload" }
        }
        val path = plugin.filename
        val apis = APIHolder.allProviders.withLock {
            APIHolder.allProviders.toList().filter { it.sourcePlugin == path }
        }
        APIHolder.allProviders.removeAll(apis)
        apis.forEach(APIHolder::removePluginMapping)
        val extractors = extractorApis.withLock { extractorApis.toList().filter { it.sourcePlugin == path } }
        extractorApis.removeAll(extractors)
    }

    private fun Info.toNotLoaded(reason: AnimeExtension.NotLoaded.Reason) = AnimeExtension.NotLoaded(
        name = name,
        pkgName = pkgName,
        versionName = version.toString(),
        versionCode = version,
        isShared = false,
        signatures = listOf(signingKey),
        signatureHash = signingKey,
        contentWarning = contentWarning,
        isTorrent = isTorrent,
        lang = lang,
        reason = reason,
    )

    @Serializable
    private data class Manifest(
        val pluginClassName: String,
        val requiresResources: Boolean = false,
    )

    /** What the list said about an installed extension. The file itself only has its name and version. */
    @Serializable
    private data class Info(
        val name: String,
        val pkgName: String,
        val version: Long,
        val lang: String,
        val contentWarning: ContentWarning,
        val isTorrent: Boolean,
        val signingKey: String,
    )

    companion object {
        private const val CODE_EXTENSION = "cs3"
        private const val ICON_EXTENSION = "icon"
        private const val INFO_EXTENSION = "json"

        private fun directory(context: Context) = File(context.filesDir, "cloudstream")

        fun getIcon(context: Context, pkgName: String): Bitmap? =
            BitmapFactory.decodeFile(File(directory(context), "$pkgName.$ICON_EXTENSION").path)
    }
}
