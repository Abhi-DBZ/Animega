package eu.kanade.presentation.more.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import eu.kanade.tachiyomi.data.anilist.AniListAccount
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import mihon.app.di.appGraph
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import java.io.File
import java.time.Instant
import java.time.ZoneId
import kotlin.time.Duration.Companion.milliseconds

/** The AniList account that's logged in, or null. */
@Composable
fun rememberAniListAccount(): State<AniListAccount?> {
    val context = LocalContext.current
    return remember { context.appGraph.aniListAccounts.current }.collectAsState(initial = null)
}

/** The picture chosen in the app, or null to show the one of the account. */
@Composable
internal fun rememberProfilePicture(): State<File?> {
    val context = LocalContext.current
    return remember { context.appGraph.profilePicture.current }.collectAsState(initial = null)
}

@Composable
fun ProfileAvatar(
    account: AniListAccount?,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val ownPicture by rememberProfilePicture()
    val picture = ownPicture ?: account?.avatarUrl
    Surface(
        modifier = modifier.size(size),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Default.Person,
                contentDescription = null,
                modifier = Modifier.size(size * 0.6f),
            )
            if (picture != null) {
                AsyncImage(
                    model = picture,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            }
        }
    }
}

/** Leads to the profile page from the top of More. */
@Composable
fun ProfileCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val account by rememberAniListAccount()
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ProfileAvatar(account = account, size = 48.dp)
            ProfileName(account = account, modifier = Modifier.weight(1f))
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Who is logged in, on top of the profile page. Without an account it shows what's in the library. */
@Composable
fun ProfileHeader(account: AniListAccount?, modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxWidth()) {
        val banner = account?.user?.bannerImage
        if (banner != null) {
            AsyncImage(
                model = banner,
                contentDescription = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(BANNER_HEIGHT),
                contentScale = ContentScale.Crop,
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(BANNER_HEIGHT)
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            1f to MaterialTheme.colorScheme.surfaceContainer,
                        ),
                    ),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(BANNER_HEIGHT)
                    .background(
                        Brush.verticalGradient(
                            0f to MaterialTheme.colorScheme.primaryContainer,
                            1f to MaterialTheme.colorScheme.surfaceContainer,
                        ),
                    ),
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = if (banner != null) 64.dp else 32.dp, end = 16.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ProfilePictureButton(account = account)
            Spacer(modifier = Modifier.height(12.dp))
            ProfileName(account = account, horizontalAlignment = Alignment.CenterHorizontally)
            Spacer(modifier = Modifier.height(12.dp))
            if (account != null) AccountDates(account) else LibraryTotalsRow()
        }
    }
}

/** "Joined 2022", and "Log in again in 12 days" once that's soon. */
@Composable
private fun AccountDates(account: AniListAccount) {
    val joined = account.user?.createdAt?.let { Instant.ofEpochSecond(it).atZone(ZoneId.systemDefault()).year }
    val daysLeft = account.loginEndsAt?.let { (it - System.currentTimeMillis()).milliseconds.inWholeDays }
    val texts = listOfNotNull(
        joined?.let { stringResource(TLMR.strings.profile_joined, it.toString()) },
        daysLeft?.coerceAtLeast(0)
            ?.takeIf { it <= LOGIN_REMINDER_DAYS }
            ?.let { stringResource(TLMR.strings.profile_login_ends, it.toString()) },
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        texts.forEach { text ->
            Text(
                text = text,
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

@Composable
private fun LibraryTotalsRow() {
    val totals by rememberLibraryTotals()
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ProfileTile(value = totals?.anime?.toString(), label = stringResource(AYMR.strings.label_anime))
        ProfileTile(value = totals?.manga?.toString(), label = stringResource(AYMR.strings.label_manga))
        ProfileTile(
            value = totals?.episodesSeen?.toString(),
            label = stringResource(TLMR.strings.profile_episodes_watched),
        )
    }
}

@Composable
private fun ProfileName(
    account: AniListAccount?,
    modifier: Modifier = Modifier,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
) {
    Column(modifier = modifier, horizontalAlignment = horizontalAlignment) {
        Text(
            text = account?.name ?: stringResource(TLMR.strings.profile_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = stringResource(
                if (account != null) TLMR.strings.profile_connected else TLMR.strings.profile_not_connected,
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
internal fun RowScope.ProfileTile(value: String?, label: String) {
    Surface(
        modifier = Modifier.weight(1f),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value ?: "–",
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private data class LibraryTotals(val anime: Long, val manga: Long, val episodesSeen: Long)

@Composable
private fun rememberLibraryTotals(): State<LibraryTotals?> {
    val context = LocalContext.current
    return remember {
        combine(
            context.appGraph.getLibraryAnime.subscribe(),
            context.appGraph.getLibraryManga.subscribe(),
        ) { animeRows, mangaRows ->
            // A title has one row for each of its categories
            val anime = animeRows.distinctBy { it.id }
            LibraryTotals(
                anime = anime.size.toLong(),
                manga = mangaRows.distinctBy { it.id }.size.toLong(),
                episodesSeen = anime.sumOf { it.seenCount },
            )
        }
            .flowOn(Dispatchers.IO)
    }.collectAsState(initial = null)
}

private val BANNER_HEIGHT = 120.dp
private const val LOGIN_REMINDER_DAYS = 30
