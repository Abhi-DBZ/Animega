package mihon.core.migration.migrations

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import mihon.core.migration.Migration
import mihon.core.migration.MigrationContext
import tachiyomi.core.common.preference.PreferenceStore
import tachiyomi.domain.library.service.LibraryPreferences

/**
 * Anime, manga and Browse share their covers per row. The number for manga is kept, or the one for anime if manga has
 * none.
 */
@Inject
@ContributesIntoSet(AppScope::class)
class SharedCoverColumnsMigration(
    private val preferenceStore: PreferenceStore,
    private val libraryPreferences: LibraryPreferences,
) : Migration {
    override val version = 164f

    override suspend fun invoke(migrationContext: MigrationContext): Boolean {
        listOf(
            "pref_animelib_columns_portrait_key" to libraryPreferences.portraitColumns,
            "pref_animelib_columns_landscape_key" to libraryPreferences.landscapeColumns,
        ).forEach { (animeKey, shared) ->
            val anime = preferenceStore.getInt(animeKey, 0)
            if (!shared.isSet() && anime.isSet()) shared.set(anime.get())
            anime.delete()
        }

        return true
    }
}
