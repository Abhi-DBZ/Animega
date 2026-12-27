package eu.kanade.presentation.home

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import eu.kanade.tachiyomi.data.reminder.AiringReminder
import eu.kanade.tachiyomi.util.system.toast
import mihon.app.di.appGraph
import tachiyomi.i18n.tail.TLMR

/** Sets a reminder or takes it back, says so, and asks for the permission to show it. */
@Composable
internal fun rememberReminderToggle(): (AiringReminder) -> Unit {
    val context = LocalContext.current
    val permissionRequest = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        context.toast(if (granted) TLMR.strings.reminder_added else TLMR.strings.reminder_not_allowed)
    }
    return remember(context, permissionRequest) {
        { reminder ->
            val isSet = context.appGraph.airingReminders.toggle(reminder)
            when {
                !isSet -> context.toast(TLMR.strings.reminder_removed)

                // Answers at once if it's already allowed
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                    permissionRequest.launch(Manifest.permission.POST_NOTIFICATIONS)
                }

                else -> context.toast(TLMR.strings.reminder_added)
            }
        }
    }
}
