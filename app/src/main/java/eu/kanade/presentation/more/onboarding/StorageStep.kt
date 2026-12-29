package eu.kanade.presentation.more.onboarding

import android.content.ActivityNotFoundException
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.more.settings.screen.SettingsDataScreen
import eu.kanade.presentation.more.settings.widget.PreferenceCard
import eu.kanade.presentation.more.settings.widget.TextPreferenceWidget
import eu.kanade.presentation.more.settings.widget.groupedRowShape
import eu.kanade.tachiyomi.util.system.isTvBox
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.coroutines.flow.collectLatest
import mihon.app.di.appGraph
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Folder
import tachiyomi.core.common.storage.AndroidStorageFolderProvider
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

internal class StorageStep : OnboardingStep {

    override val titleRes = TLMR.strings.onboarding_storage_title
    override val subtitleRes = TLMR.strings.onboarding_storage_summary
    override val icon = MaterialSymbols.Rounded.Folder

    private var _isComplete by mutableStateOf(false)

    override val isComplete: Boolean
        get() = _isComplete

    @Composable
    override fun Content() {
        val context = LocalContext.current

        val isTvBox = isTvBox(context)
        val storagePref = remember { context.appGraph.storagePreferences.baseStorageDirectory }
        val folderProvider = remember { AndroidStorageFolderProvider(context) }
        val pickStorageLocation = SettingsDataScreen.storageLocationPicker(storagePref)

        if (!storagePref.isSet()) {
            folderProvider.directory().mkdirs()
            storagePref.set(folderProvider.path())
            storagePref.changes()
        }

        PreferenceCard(shape = groupedRowShape(isFirst = true, isLast = true)) {
            TextPreferenceWidget(
                title = stringResource(TLMR.strings.onboarding_storage_folder),
                subtitle = SettingsDataScreen.storageLocationText(storagePref),
                icon = MaterialSymbols.Rounded.Folder,
                onPreferenceClick = {
                    if (isTvBox) {
                        folderProvider.directory().mkdirs()
                        storagePref.set(folderProvider.path())
                    } else {
                        try {
                            pickStorageLocation.launch(null)
                        } catch (e: ActivityNotFoundException) {
                            context.toast(MR.strings.file_picker_error)
                        }
                    }
                },
            )
        }
        Text(
            text = stringResource(TLMR.strings.onboarding_storage_hint),
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        LaunchedEffect(Unit) {
            storagePref.changes()
                .collectLatest { _isComplete = storagePref.isSet() }
        }
    }
}
