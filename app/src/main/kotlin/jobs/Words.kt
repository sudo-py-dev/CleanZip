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

/** With the name of the archive. */
internal val JobKind.title get() =
    when (this) {
        JobKind.EXTRACT -> R.string.extracting
        JobKind.COMPRESS -> R.string.making
        JobKind.TEST -> R.string.testing
        JobKind.CONVERT -> R.string.converting
        JobKind.REPAIR -> R.string.repairing
        JobKind.CHANGE -> R.string.changing
    }

/** Without it, for a locked phone. */
internal val JobKind.shortTitle get() =
    when (this) {
        JobKind.EXTRACT -> R.string.work_extract
        JobKind.COMPRESS, JobKind.CONVERT -> R.string.work_compress
        JobKind.TEST -> R.string.work_test
        JobKind.REPAIR -> R.string.work_repair
        JobKind.CHANGE -> R.string.work_change
    }

@Composable
internal fun titleOf(job: Job) = stringResource(job.kind.title, together(job.file.name))
