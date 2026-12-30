package com.cleanzip.app.jobs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.cleanzip.app.R
import com.cleanzip.app.desk.Ending
import com.cleanzip.app.desk.Job
import com.cleanzip.app.desk.Notice
import com.cleanzip.app.desk.textOf
import com.cleanzip.app.ui.AppCard
import com.cleanzip.app.ui.ButtonJob
import com.cleanzip.app.ui.IconAction
import com.cleanzip.app.ui.Message
import com.cleanzip.app.ui.Page
import com.cleanzip.app.ui.RowInk
import com.cleanzip.app.ui.SmoothBar
import com.cleanzip.app.ui.ThingRow
import com.cleanzip.app.ui.WorkButton
import com.cleanzip.app.ui.atEdge
import com.cleanzip.app.ui.rowInk
import com.cleanzip.app.ui.sizeText
import com.cleanzip.app.ui.theme.Motion
import com.cleanzip.app.ui.theme.Space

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
) { modifier ->
    if (jobs.isEmpty()) {
        Message(R.drawable.ic_checklist, stringResource(R.string.no_jobs), modifier)
    } else {
        LazyColumn(modifier, contentPadding = PaddingValues(vertical = Space.s)) {
            items(jobs, key = { it.id }) { job ->
                Box(Modifier.animateItem(placementSpec = Motion.open()).padding(vertical = Space.xs)) {
                    AppCard { JobRow(job, actions) }
                }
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
) {
    val colors = MaterialTheme.colorScheme
    val made = job.ending?.made.orEmpty()
    val usual = rowInk()
    val (icon, ink) =
        when (job.ending) {
            null -> (if (job.work.isWaiting) R.drawable.ic_schedule else R.drawable.ic_archive) to usual
            is Ending.Done -> R.drawable.ic_check to usual.with(colors.tertiary, colors.tertiaryContainer)
            is Ending.Stopped -> R.drawable.ic_stop to usual
            is Ending.Failed -> R.drawable.ic_error to usual.with(colors.error, colors.secondaryContainer)
        }
    val open = if (made.isEmpty()) Modifier else Modifier.clickable { actions.onOpen(job) }
    ThingRow(
        icon,
        job.file.name,
        null,
        open,
        ink,
        inset = 0.dp,
        under = {
            About(job)
            if (job.isOpen && !job.work.isWaiting) SmoothBar(job.work.part, Modifier.padding(top = Space.xs))
        },
    ) {
        if (job.isOpen && job.work.isWaiting) {
            val text = stringResource(R.string.remove, job.file.name)
            IconAction(R.drawable.ic_close, text, Modifier.atEdge(end = true)) { actions.onStop(job) }
        }
    }
}

@Composable
private fun About(job: Job) {
    val text =
        when (val ending = job.ending) {
            null -> if (job.asks != null) stringResource(R.string.needs_answer) else howFar(job.work)
            is Ending.Done ->
                ending.partly?.let { textOf(it) }
                    ?: stringResource(R.string.ready, sizeText(ending.bytes))
            is Ending.Stopped -> textOf(Notice.Stopped(ending.files))
            is Ending.Failed -> textOf(ending.problem)
        }
    val colors = MaterialTheme.colorScheme
    val color = if (job.ending is Ending.Failed) colors.error else colors.onSurfaceVariant
    Text(text, color = color, style = MaterialTheme.typography.bodyMedium)
}

private fun RowInk.with(
    icon: Color,
    box: Color,
) = RowInk(text, quiet, icon, box)
