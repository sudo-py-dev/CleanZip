package com.cleanfolder.app.jobs

import android.content.res.Resources
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.cleanfolder.app.R
import com.cleanfolder.app.desk.Job
import com.cleanfolder.app.desk.JobKind
import com.cleanfolder.app.desk.Work
import com.cleanfolder.app.ui.gliding
import com.cleanfolder.app.ui.short
import com.cleanfolder.app.ui.sizeText

/** The number runs together with the bar. */
@Composable
internal fun howFar(work: Work): String {
    if (work.isWaiting) return stringResource(R.string.waits)
    val part by gliding(work.part)
    if (work.size == 0L) return stringResource(R.string.percent, (part * 100).toInt())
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
        JobKind.DELETE -> R.string.deleting
        JobKind.MOVE -> R.string.moving
        JobKind.COPY -> R.string.copying
        JobKind.HIDE -> R.string.work_hide
        JobKind.UNHIDE -> R.string.work_unhide
    }

/** Without it, for a locked phone. */
internal val JobKind.shortTitle get() =
    when (this) {
        JobKind.EXTRACT -> R.string.work_extract
        JobKind.COMPRESS, JobKind.CONVERT -> R.string.work_compress
        JobKind.TEST -> R.string.work_test
        JobKind.REPAIR -> R.string.work_repair
        JobKind.CHANGE -> R.string.work_change
        JobKind.DELETE -> R.string.work_delete
        JobKind.MOVE -> R.string.work_move
        JobKind.COPY -> R.string.work_copy
        JobKind.HIDE -> R.string.work_hide
        JobKind.UNHIDE -> R.string.work_unhide
    }

@get:DrawableRes
internal val JobKind.icon get() =
    when (this) {
        JobKind.EXTRACT -> R.drawable.ic_extract
        JobKind.COMPRESS -> R.drawable.ic_package
        JobKind.TEST -> R.drawable.ic_verified
        JobKind.CONVERT -> R.drawable.ic_convert
        JobKind.REPAIR -> R.drawable.ic_heal
        JobKind.CHANGE -> R.drawable.ic_edit
        JobKind.DELETE -> R.drawable.ic_delete
        JobKind.MOVE -> R.drawable.ic_move
        JobKind.COPY -> R.drawable.ic_copy
        JobKind.HIDE -> R.drawable.ic_lock
        JobKind.UNHIDE -> R.drawable.ic_extract
    }

/** Of the safe folder nobody gets to know a file. */
internal fun Resources.nameOf(job: Job) = if (job.isSecret) getString(R.string.safe_folder) else job.file.name

@Composable
internal fun titleOf(job: Job) =
    if (job.isSecret) stringResource(job.kind.shortTitle) else stringResource(job.kind.title, short(job.file.name))
