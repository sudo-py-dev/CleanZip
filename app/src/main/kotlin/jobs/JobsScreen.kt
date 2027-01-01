package com.cleanfolder.app.jobs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import com.cleanfolder.app.R
import com.cleanfolder.app.desk.Ending
import com.cleanfolder.app.desk.Job
import com.cleanfolder.app.desk.Notice
import com.cleanfolder.app.desk.textOf
import com.cleanfolder.app.ui.ButtonJob
import com.cleanfolder.app.ui.ChangingIcon
import com.cleanfolder.app.ui.IconAction
import com.cleanfolder.app.ui.Message
import com.cleanfolder.app.ui.Page
import com.cleanfolder.app.ui.SmoothBar
import com.cleanfolder.app.ui.ThingRow
import com.cleanfolder.app.ui.WorkButton
import com.cleanfolder.app.ui.sizeText
import com.cleanfolder.app.ui.theme.Motion
import com.cleanfolder.app.ui.theme.Size
import com.cleanfolder.app.ui.theme.Space

class JobsActions(
    /** Shows what was made. */
    val onOpen: (Job) -> Unit = {},
    val onStop: (Job) -> Unit = {},
    val onClear: () -> Unit = {},
    val onBack: () -> Unit = {},
)

/** What runs, what waits, and what is done, in the order in which it was asked for. */
@Composable
fun JobsScreen(
    jobs: List<Job>,
    actions: JobsActions,
) = Page(
    stringResource(R.string.jobs),
    onBack = actions.onBack,
    bottom = if (jobs.isEmpty()) null else ({ WorkButton(mainOf(jobs, actions)) }),
    isWide = true,
) { modifier ->
    if (jobs.isEmpty()) {
        Message(R.drawable.ic_checklist, stringResource(R.string.no_jobs), modifier)
    } else {
        LazyColumn(modifier) {
            items(jobs, key = { it.id }) { job ->
                JobRow(job, actions, Modifier.animateItem(placementSpec = Motion.open()))
            }
        }
    }
}

@Composable
private fun mainOf(
    jobs: List<Job>,
    actions: JobsActions,
): ButtonJob {
    val running =
        jobs.firstOrNull { it.isOpen }
            ?: return ButtonJob(stringResource(R.string.clear_list), R.drawable.ic_check, onPress = actions.onClear)
    return ButtonJob(stringResource(R.string.stop), R.drawable.ic_stop, running.work.part) { actions.onStop(running) }
}

@Composable
private fun JobRow(
    job: Job,
    actions: JobsActions,
    modifier: Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val made = job.ending?.made.orEmpty()
    val name = LocalResources.current.nameOf(job)
    val (icon, color) =
        when (job.ending) {
            null -> (if (job.work.isWaiting) R.drawable.ic_schedule else job.kind.icon) to colors.secondary
            is Ending.Done -> R.drawable.ic_check to colors.tertiary
            is Ending.Stopped -> R.drawable.ic_stop to colors.onSurfaceVariant
            is Ending.Failed -> R.drawable.ic_error to colors.error
        }
    val open = if (made.isEmpty()) Modifier else Modifier.clickable { actions.onOpen(job) }
    val remove = @Composable {
        val text = stringResource(R.string.remove, name)
        IconAction(R.drawable.ic_close, text) { actions.onStop(job) }
    }
    ThingRow(
        { ChangingIcon(icon, null, Modifier.size(Size.icon), color) },
        name,
        null,
        modifier.then(open),
        under = {
            About(job)
            if (job.isOpen && !job.work.isWaiting) SmoothBar(job.work.part, Modifier.padding(top = Space.xs))
        },
        end = if (job.isOpen && job.work.isWaiting) ({ remove() }) else null,
    )
}

@Composable
private fun About(job: Job) {
    val text =
        when (val ending = job.ending) {
            null -> if (job.asks != null) stringResource(R.string.needs_answer) else howFar(job.work)
            is Ending.Done ->
                ending.note?.let { textOf(it) }
                    ?: stringResource(R.string.ready, sizeText(ending.bytes))
            is Ending.Stopped -> textOf(Notice.Stopped(ending.files))
            is Ending.Failed -> textOf(ending.problem)
        }
    val colors = MaterialTheme.colorScheme
    val color = if (job.ending is Ending.Failed) colors.error else colors.onSurfaceVariant
    Text(text, color = color, style = MaterialTheme.typography.bodyMedium)
}
