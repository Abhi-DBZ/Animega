package mihon.core.navigation

import androidx.navigation3.runtime.NavMetadataKey
import androidx.navigation3.runtime.contains
import androidx.navigation3.runtime.metadata
import androidx.navigation3.scene.Scene

/** For a page that a cover moves into. The page itself then only fades in, as sliding would pull at the cover. */
fun coverPage() = metadata {
    put(CoverPageKey, true)
}

val Scene<*>.isCoverPage: Boolean
    get() = entries.any { it.metadata.contains(CoverPageKey) }

private object CoverPageKey : NavMetadataKey<Boolean>
