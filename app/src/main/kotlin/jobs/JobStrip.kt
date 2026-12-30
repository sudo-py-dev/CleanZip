package com.cleanzip.app.jobs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.cleanzip.app.R
import com.cleanzip.app.desk.Job
import com.cleanzip.app.ui.BIG_TEXT
import com.cleanzip.app.ui.IconAction
import com.cleanzip.app.ui.SmoothBar
import com.cleanzip.app.ui.theme.Corner
import com.cleanzip.app.ui.theme.Space

/** The job that runs while the person does something else. A touch shows all of them. */
@Composable
fun JobStrip(
    job: Job,
    waiting: Int,
    onOpen: () -> Unit,
    onStop: () -> Unit,
) = Surface(
    Modifier.fillMaxWidth(),
    RoundedCornerShape(Corner.card),
    MaterialTheme.colorScheme.surfaceContainer,
) {
    Row(
        Modifier
            .clickable(onClickLabel = stringResource(R.string.jobs), onClick = onOpen)
            .padding(start = Space.l, end = Space.xs)
            .padding(vertical = Space.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                titleOf(job),
                overflow = TextOverflow.MiddleEllipsis,
                maxLines = 1,
                style = MaterialTheme.typography.titleMedium,
            )
            HowFar(job, waiting)
            if (!job.work.isWaiting) SmoothBar(job.work.part, Modifier.padding(top = Space.xs))
        }
        IconAction(R.drawable.ic_stop, stringResource(R.string.stop), onClick = onStop)
    }
}

/** By itself, because it changes many times in a second. */
@Composable
private fun HowFar(
    job: Job,
    waiting: Int,
) {
    val more = if (waiting > 0) pluralStringResource(R.plurals.more_waiting, waiting, waiting) else null
    val far = if (job.asks != null) stringResource(R.string.needs_answer) else howFar(job.work)
    Text(
        listOfNotNull(far, more).joinToString(" \u00B7 "),
        maxLines = if (LocalDensity.current.fontScale >= BIG_TEXT) 1 else 2, // the list needs the room
        overflow = TextOverflow.Ellipsis,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
    )
}
