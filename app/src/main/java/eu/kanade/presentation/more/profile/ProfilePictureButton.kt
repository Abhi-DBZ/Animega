package eu.kanade.presentation.more.profile

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.DropdownMenu
import eu.kanade.tachiyomi.data.anilist.AniListAccount
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.coroutines.launch
import mihon.app.di.appGraph
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/** The profile picture with a pencil. Tapping it picks another one from the phone. */
@Composable
internal fun ProfilePictureButton(account: AniListAccount?, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val profilePicture = remember { context.appGraph.profilePicture }
    val ownPicture by rememberProfilePicture()
    var isMenuOpen by remember { mutableStateOf(false) }
    var pickedPicture by remember { mutableStateOf<Bitmap?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            pickedPicture = profilePicture.load(uri)
            if (pickedPicture == null) context.toast(TLMR.strings.profile_picture_failed)
        }
    }
    val pickPicture = { picker.launch(PickVisualMediaRequest(ImageOnly)) }

    pickedPicture?.let { picture ->
        ProfilePictureCropDialog(
            picture = picture,
            onDismissRequest = { pickedPicture = null },
            onConfirm = { part ->
                pickedPicture = null
                scope.launch {
                    if (!profilePicture.set(picture, part)) context.toast(TLMR.strings.profile_picture_failed)
                }
            },
        )
    }

    Box(modifier = modifier) {
        ProfileAvatar(
            account = account,
            size = 96.dp,
            modifier = Modifier
                .clip(CircleShape)
                .clickable(
                    onClickLabel = stringResource(TLMR.strings.profile_picture_change),
                    role = Role.Button,
                    onClick = {
                        if (ownPicture == null) {
                            pickPicture()
                        } else {
                            isMenuOpen = true
                        }
                    },
                ),
        )
        Icon(
            imageVector = Icons.Default.Edit,
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .background(MaterialTheme.colorScheme.surfaceContainer, CircleShape)
                .padding(3.dp)
                .background(MaterialTheme.colorScheme.primary, CircleShape)
                .padding(6.dp)
                .size(16.dp),
            tint = MaterialTheme.colorScheme.onPrimary,
        )
        DropdownMenu(
            expanded = isMenuOpen,
            onDismissRequest = { isMenuOpen = false },
            offset = DpOffset.Zero,
        ) {
            DropdownMenuItem(
                text = { Text(text = stringResource(TLMR.strings.profile_picture_change)) },
                onClick = {
                    isMenuOpen = false
                    pickPicture()
                },
            )
            DropdownMenuItem(
                text = { Text(text = stringResource(TLMR.strings.profile_picture_remove)) },
                onClick = {
                    isMenuOpen = false
                    scope.launch { profilePicture.remove() }
                },
            )
        }
    }
}
