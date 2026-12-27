package eu.kanade.presentation.more.settings.screen.about

import com.mikepenz.aboutlibraries.Libs
import com.mikepenz.aboutlibraries.entity.Library

/**
 * Shows the parts of a big library as one. Every part, author and license is still named, and parts with a license of
 * their own stay apart.
 */
internal fun Libs.groupedByFamily(): Libs {
    val grouped = libraries
        .groupBy { library -> (familyOf(library.uniqueId) ?: library.uniqueId) to library.licenses }
        .map { (key, parts) -> if (parts.size == 1) parts.single() else merge(key.first, parts) }
    return copy(libraries = grouped.sortedBy { it.name.lowercase() })
}

private fun merge(family: String, parts: List<Library>): Library {
    return parts.first().copy(
        uniqueId = "$family:${parts.first().uniqueId}",
        artifactVersion = parts.map { it.artifactVersion }.distinct().singleOrNull(),
        name = family,
        description = parts.joinToString("\n") { it.artifactId },
        developers = parts.flatMap { it.developers }.distinct(),
        funding = parts.flatMapTo(mutableSetOf()) { it.funding },
    )
}

private fun familyOf(uniqueId: String): String? {
    val group = uniqueId.substringBefore(':')
    return FAMILIES
        .filter { (prefix) -> group == prefix || group.startsWith("$prefix.") }
        .maxByOrNull { (prefix) -> prefix.length }
        ?.second
}

/** The start of the group ids by the name shown for them. The longest one that fits counts. */
private val FAMILIES = listOf(
    "androidx" to "Android Jetpack",
    "com.apollographql" to "Apollo Kotlin",
    "io.coil-kt" to "Coil",
    "org.jetbrains.compose" to "Compose Multiplatform",
    "org.jetbrains.androidx" to "Compose Multiplatform",
    "com.google.android.gms" to "Google Play services",
    "com.google.android.datatransport" to "Google Play services",
    "com.google.firebase" to "Google Play services",
    "com.google.guava" to "Guava",
    "uy.kohesive.injekt" to "Injekt",
    "androidx.compose" to "Jetpack Compose",
    "org.jetbrains.kotlin" to "Kotlin",
    "org.jetbrains.kotlinx" to "Kotlin",
    "com.mohamedrejeb.ksoup" to "Ksoup",
    "com.materialkolor" to "MaterialKolor",
    "dev.zacsweers.metro" to "Metro",
    "dev.icerock.moko" to "moko",
    "com.squareup.okhttp3" to "OkHttp",
    "dev.rikka.shizuku" to "Shizuku",
    "com.arthenica" to "Smart Exception",
    "app.cash.sqldelight" to "SQLDelight",
    "io.github.pdvrieze.xmlutil" to "XmlUtil",
    "com.squareup.zstd" to "Zstd",
)
