package mihon.core.migration.migrations

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import mihon.core.migration.Migration
import mihon.core.migration.MigrationContext
import tachiyomi.domain.download.service.DownloadPreferences

/** Asking for the quality before a download is the default for new users only. */
@Inject
@ContributesIntoSet(AppScope::class)
class AskForVideoMigration(
    private val downloadPreferences: DownloadPreferences,
) : Migration {
    override val version = 184f

    override suspend fun invoke(migrationContext: MigrationContext): Boolean {
        if (!downloadPreferences.askForVideo.isSet()) downloadPreferences.askForVideo.set(false)
        return true
    }
}
