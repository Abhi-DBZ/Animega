package eu.kanade.tachiyomi.ui.download.anime

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.AppBarActions
import eu.kanade.presentation.components.relativeDateText
import eu.kanade.presentation.more.settings.widget.PreferenceCard
import eu.kanade.presentation.more.settings.widget.PrefsHorizontalPadding
import eu.kanade.presentation.more.settings.widget.groupedRowShape
import eu.kanade.presentation.util.relativeTimeSpanString
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadIssue
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadIssueLog
import kotlinx.collections.immutable.persistentListOf
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import mihon.core.navigation.LocalNavigator
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.theme.accent
import kotlin.time.Instant

/**
 * The last anime download failures, newest first: each video that failed, and each download that
 * gave up, also after it left the queue.
 */
@Composable
fun AnimeDownloadIssuesScreen() {
    val navigator = LocalNavigator.current
    val viewModel = metroViewModel<AnimeDownloadIssuesViewModel>()
    val issues by viewModel.issues.collectAsStateWithLifecycle()

    Scaffold(
        topBar = { scrollBehavior ->
            AppBar(
                title = stringResource(TLMR.strings.label_recent_download_issues),
                navigateUp = navigator::pop,
                actions = {
                    if (issues.isNotEmpty()) {
                        AppBarActions(
                            persistentListOf(
                                AppBar.Action(
                                    title = stringResource(TLMR.strings.action_clear_download_issues),
                                    icon = Icons.Outlined.DeleteSweep,
                                    onClick = viewModel::clear,
                                ),
                            ),
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { contentPadding ->
        if (issues.isEmpty()) {
            EmptyScreen(
                stringRes = TLMR.strings.download_issues_empty,
                modifier = Modifier.padding(contentPadding),
            )
        } else {
            val days = remember(issues) { issues.groupBy { it.date } }
            LazyColumn(contentPadding = contentPadding) {
                days.forEach { (date, issuesOfDay) ->
                    item { DayHeading(date) }
                    itemsIndexed(issuesOfDay) { index, issue ->
                        DownloadIssueItem(
                            issue = issue,
                            shape = groupedRowShape(isFirst = index == 0, isLast = index == issuesOfDay.lastIndex),
                        )
                    }
                }
            }
        }
    }
}

private val AnimeDownloadIssue.date: LocalDate
    get() = Instant.fromEpochMilliseconds(time).toLocalDateTime(TimeZone.currentSystemDefault()).date

@Composable
private fun DayHeading(date: LocalDate) {
    Text(
        text = relativeDateText(date),
        modifier = Modifier.padding(start = PrefsHorizontalPadding + 4.dp, top = 16.dp, bottom = 8.dp),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.accent,
    )
}

@Composable
private fun DownloadIssueItem(issue: AnimeDownloadIssue, shape: Shape) {
    val hasGivenUp = issue.outcome == AnimeDownloadIssue.Outcome.FAILED
    PreferenceCard(shape = shape) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            OutcomeIcon(issue.outcome)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = issue.animeTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = issue.episodeName,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = issue.failure.reason,
                    color = if (hasGivenUp) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall,
                )
                if (issue.failure.failedVideos.isNotEmpty()) {
                    Text(
                        text = stringResource(
                            TLMR.strings.download_failed_videos,
                            issue.failure.failedVideos.joinToString(),
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                val outcome = when (issue.outcome) {
                    AnimeDownloadIssue.Outcome.NEXT_VIDEO -> TLMR.strings.download_issue_next_video
                    AnimeDownloadIssue.Outcome.RETRIED -> TLMR.strings.download_issue_retried
                    AnimeDownloadIssue.Outcome.FAILED -> TLMR.strings.download_issue_failed
                }
                Text(
                    text = listOf(relativeTimeSpanString(issue.time), issue.sourceName, stringResource(outcome))
                        .joinToString(" • "),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun OutcomeIcon(outcome: AnimeDownloadIssue.Outcome) {
    val colors = MaterialTheme.colorScheme
    val hasGivenUp = outcome == AnimeDownloadIssue.Outcome.FAILED
    Box(
        modifier = Modifier
            .size(40.dp)
            .background(if (hasGivenUp) colors.errorContainer else colors.secondaryContainer, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = when (outcome) {
                AnimeDownloadIssue.Outcome.NEXT_VIDEO -> Icons.Outlined.SkipNext
                AnimeDownloadIssue.Outcome.RETRIED -> Icons.Outlined.Refresh
                AnimeDownloadIssue.Outcome.FAILED -> Icons.Outlined.ErrorOutline
            },
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = if (hasGivenUp) colors.onErrorContainer else colors.onSecondaryContainer,
        )
    }
}

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class)
class AnimeDownloadIssuesViewModel(
    private val issueLog: AnimeDownloadIssueLog,
) : ViewModel() {
    val issues = issueLog.issues

    fun clear() = issueLog.clear()
}
