package eu.kanade.tachiyomi.data.sync.models

import dev.icerock.moko.resources.StringResource
import kotlinx.collections.immutable.persistentListOf
import tachiyomi.i18n.tail.TLMR

data class SyncTriggerOptions(
    val syncOnAppStart: Boolean = false,
    val syncOnAppResume: Boolean = false,
    val syncOnLibraryUpdate: Boolean = true,
    val syncAfterLibraryUpdate: Boolean = false,
) {
    companion object {
        val mainOptions = persistentListOf(
            Entry(
                label = TLMR.strings.sync_on_app_start,
                getter = SyncTriggerOptions::syncOnAppStart,
                setter = { options, enabled -> options.copy(syncOnAppStart = enabled) },
            ),
            Entry(
                label = TLMR.strings.sync_on_app_resume,
                getter = SyncTriggerOptions::syncOnAppResume,
                setter = { options, enabled -> options.copy(syncOnAppResume = enabled) },
            ),
            Entry(
                label = TLMR.strings.sync_on_library_update,
                getter = SyncTriggerOptions::syncOnLibraryUpdate,
                setter = { options, enabled -> options.copy(syncOnLibraryUpdate = enabled) },
            ),
            Entry(
                label = TLMR.strings.sync_after_library_update,
                getter = SyncTriggerOptions::syncAfterLibraryUpdate,
                setter = { options, enabled -> options.copy(syncAfterLibraryUpdate = enabled) },
            ),
        )
    }

    data class Entry(
        val label: StringResource,
        val getter: (SyncTriggerOptions) -> Boolean,
        val setter: (SyncTriggerOptions, Boolean) -> SyncTriggerOptions,
    )
}
