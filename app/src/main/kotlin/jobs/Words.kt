package com.cleanzip.app.jobs

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.cleanzip.app.R
import com.cleanzip.app.desk.Job
import com.cleanzip.app.desk.JobKind
import com.cleanzip.app.desk.Work
import com.cleanzip.app.ui.gliding
import com.cleanzip.app.ui.sizeText
import com.cleanzip.app.ui.together

/** The number runs together with the bar. */
@Composable
internal fun howFar(work: Work): String {
    if (work.isWaiting) return stringResource(R.string.waits)
    val part by gliding(work.part)
    val done = stringResource(R.string.done_of, sizeText((work.size * part.toDouble()).toLong()), sizeText(work.size))
    val left = work.secondsLeft ?: return done
    val time =
        if (left < 60) {
            pluralStringResource(R.plurals.seconds_left, left, left)
        } else {
            pluralStringResource(R.plurals.minutes_left, (left + 30) / 60, (left + 30) / 60)
        }
    return "$done, $time"
}

internal val JobKind.title get() = if (this == JobKind.EXTRACT) R.string.extracting else R.string.making

@Composable
internal fun titleOf(job: Job) = stringResource(job.kind.title, together(job.file.name))
