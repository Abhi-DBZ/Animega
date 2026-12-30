package eu.kanade.presentation.home

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.core.app.NotificationManagerCompat
import eu.kanade.tachiyomi.data.reminder.AiringReminder
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.coroutines.delay
import mihon.app.di.appGraph
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import kotlin.time.Duration.Companion.seconds

/**
 * Sets a reminder or takes it back, says so, and asks for the permission to show it. Without the permission the
 * reminder is taken back, as it would never come.
 */
@Composable
internal fun rememberReminderToggle(): (AiringReminder) -> Unit {
    val context = LocalContext.current
    var askedForMedia by rememberSaveable { mutableStateOf<Long?>(null) }
    var isRefused by rememberSaveable { mutableStateOf(false) }
    val onAnswer = { isAllowed: Boolean ->
        if (isAllowed) {
            context.toast(TLMR.strings.reminder_added)
        } else {
            askedForMedia?.let(context.appGraph.airingReminders::cancel)
            isRefused = true
        }
        askedForMedia = null
    }
    val permissionRequest = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = onAnswer,
    )
    if (isRefused) NotificationsNeededMessage(onDismiss = { isRefused = false })

    return remember(context, permissionRequest) {
        { reminder ->
            if (context.appGraph.airingReminders.toggle(reminder)) {
                askedForMedia = reminder.mediaId
                // Answers at once if it's already allowed
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    permissionRequest.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    onAnswer(NotificationManagerCompat.from(context).areNotificationsEnabled())
                }
            } else {
                context.toast(TLMR.strings.reminder_removed)
            }
        }
    }
}

/** Says at the bottom of the screen what is needed, with a button that leads there. */
@Composable
private fun NotificationsNeededMessage(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    LaunchedEffect(Unit) {
        delay(MESSAGE_TIME)
        currentOnDismiss()
    }
    Popup(popupPositionProvider = BottomOfWindow) {
        Snackbar(
            modifier = Modifier
                .padding(start = 12.dp, end = 12.dp, bottom = 96.dp)
                .widthIn(max = 560.dp),
            action = {
                TextButton(
                    onClick = {
                        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                        context.startActivity(intent)
                        onDismiss()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = SnackbarDefaults.actionColor),
                ) {
                    Text(text = stringResource(MR.strings.action_settings))
                }
            },
        ) {
            Text(text = stringResource(TLMR.strings.reminder_not_allowed))
        }
    }
}

private object BottomOfWindow : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ) = IntOffset(
        x = (windowSize.width - popupContentSize.width) / 2,
        y = windowSize.height - popupContentSize.height,
    )
}

private val MESSAGE_TIME = 8.seconds
