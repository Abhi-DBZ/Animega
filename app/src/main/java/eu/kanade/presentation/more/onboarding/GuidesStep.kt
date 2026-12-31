package eu.kanade.presentation.more.onboarding

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import dev.icerock.moko.resources.StringResource
import eu.kanade.presentation.more.settings.widget.PreferenceCard
import eu.kanade.presentation.more.settings.widget.TextPreferenceWidget
import eu.kanade.presentation.more.settings.widget.groupedRowShape
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Explore
import mihon.icons.materialsymbols.rounded.Person
import mihon.icons.materialsymbols.rounded.RocketLaunch
import mihon.icons.materialsymbols.rounded.Storage
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/** Where to go from here. All of it can wait. */
internal class GuidesStep(
    private val onRestoreBackup: () -> Unit,
    private val onOpenAccounts: () -> Unit,
    private val onOpenStores: (isManga: Boolean) -> Unit,
) : OnboardingStep {

    override val titleRes = TLMR.strings.onboarding_ready_title
    override val subtitleRes = TLMR.strings.onboarding_ready_summary
    override val icon = MaterialSymbols.Rounded.RocketLaunch
    override val isComplete = true

    @Composable
    override fun Content() {
        val rows = listOf(
            Row(
                TLMR.strings.stores_anime,
                TLMR.strings.stores_anime_summary,
                MaterialSymbols.Rounded.Explore,
            ) { onOpenStores(false) },
            Row(
                TLMR.strings.stores_manga,
                TLMR.strings.stores_manga_summary,
                MaterialSymbols.Rounded.Explore,
            ) { onOpenStores(true) },
            Row(
                TLMR.strings.onboarding_connect_account,
                TLMR.strings.onboarding_connect_account_summary,
                MaterialSymbols.Rounded.Person,
                onOpenAccounts,
            ),
            Row(
                MR.strings.pref_restore_backup,
                TLMR.strings.onboarding_restore_summary,
                MaterialSymbols.Rounded.Storage,
                onRestoreBackup,
            ),
        )
        rows.forEachIndexed { index, row ->
            PreferenceCard(shape = groupedRowShape(isFirst = index == 0, isLast = index == rows.lastIndex)) {
                TextPreferenceWidget(
                    title = stringResource(row.titleRes),
                    subtitle = stringResource(row.subtitleRes),
                    icon = row.icon,
                    onPreferenceClick = row.onClick,
                )
            }
        }
    }

    private class Row(
        val titleRes: StringResource,
        val subtitleRes: StringResource,
        val icon: ImageVector,
        val onClick: () -> Unit,
    )
}
